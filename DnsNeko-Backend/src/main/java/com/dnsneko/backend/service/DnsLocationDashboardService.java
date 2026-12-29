package com.dnsneko.backend.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.entity.DnsLocationRefreshTask;
import com.dnsneko.backend.entity.DnsLocationStat;
import com.dnsneko.backend.entity.DnsRecord;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.mapper.DnsLocationRefreshTaskMapper;
import com.dnsneko.backend.mapper.DnsLocationStatMapper;
import com.dnsneko.backend.mapper.DnsRecordMapper;
import com.dnsneko.backend.mapper.RootDomainMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.vo.AdminDashboardOverviewVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.InetAddress;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Service
@RequiredArgsConstructor
public class DnsLocationDashboardService {

    private static final int SNAPSHOT_INSERT_BATCH_SIZE = 200;
    private static final int STATUS_PENDING = 0;
    private static final int STATUS_RUNNING = 1;
    private static final int STATUS_SUCCESS = 2;
    private static final int STATUS_FAILED = 3;
    private static final int TRIGGER_SCHEDULED = 0;
    private static final int TRIGGER_MANUAL = 1;
    private static final int PAGE_SIZE = 200;
    private static final long LOOKUP_INTERVAL_MILLIS = 1050L;
    private static final long STALE_RUNNING_MINUTES = 30L;
    private static final long DNS_LOOKUP_TIMEOUT_SECONDS = 5L;
    private static final ExecutorService DNS_LOOKUP_EXECUTOR = Executors.newCachedThreadPool(r -> {
        Thread thread = new Thread(r, "dns-location-lookup");
        thread.setDaemon(true);
        return thread;
    });
    private static final int MAX_LOG_LINES = 80;
    private static final int MAX_SAMPLE_DOMAINS = 6;
    private static final Map<String, Integer> CATEGORY_PRIORITY = buildCategoryPriority();
    private static final String CATEGORY_WEBSITE = "website";
    private static final String CATEGORY_MAIL = "mail";
    private static final String CATEGORY_TXT = "txt";
    private static final String CATEGORY_NS = "ns";
    private static final String CATEGORY_OTHER = "other";

    private final DnsLocationRefreshTaskMapper refreshTaskMapper;
    private final DnsLocationStatMapper locationStatMapper;
    private final DnsRecordMapper dnsRecordMapper;
    private final SubdomainMapper subdomainMapper;
    private final RootDomainMapper rootDomainMapper;
    private final IpLocationService ipLocationService;
    private final CacheManager cacheManager;
    @Qualifier("dashboardRefreshExecutor")
    private final java.util.concurrent.Executor dashboardRefreshExecutor;

    @Cacheable(
            cacheNames = RedisCacheConfig.DNS_LOCATION_OVERVIEW_CACHE,
            key = "'default'",
            condition = "#geoPoints == null && #logs == null",
            unless = "#result == null"
    )
    public AdminDashboardOverviewVO buildOverview(List<AdminDashboardOverviewVO.GeoPointVO> geoPoints, List<String> logs) {
        recoverStaleRunningTasks();
        AdminDashboardOverviewVO overview = new AdminDashboardOverviewVO();
        DnsLocationRefreshTask latestTask = getLatestTask();
        DnsLocationRefreshTask latestSuccessTask = getLatestSuccessTask();
        if (latestTask != null) {
            overview.setLastUpdatedAt(latestSuccessTask == null ? latestTask.getLastSuccessAt() : latestSuccessTask.getLastSuccessAt());
            overview.setNextUpdatedAt(latestTask.getNextRunAt());
            overview.setLatestTaskStatus(latestTask.getStatus());
            overview.setLatestTaskMessage(latestTask.getMessage());
            overview.setLatestProgressPercent(latestTask.getProgressPercent() == null ? 0D : latestTask.getProgressPercent().doubleValue());
            overview.setLogs(logs != null ? logs : splitLogs(latestTask.getLogText()));
        }
        List<DnsLocationStat> stats = loadLatestLocationStats(latestTask, latestSuccessTask);
        if (geoPoints == null) {
            geoPoints = convertGeoPoints(stats);
        }
        overview.setGeoPoints(geoPoints);
        overview.setNsHubPoints(buildNsHubPoints());
        overview.setTotalGeoPoints(geoPoints.size());
        overview.setResolvedIpCount(stats.stream().mapToInt(item -> defaultInt(item.getIpCount())).sum());
        overview.setTotalIspCount(countDistinctIsp(stats));
        overview.setTotalMappedDomains(stats.stream().mapToInt(item -> defaultInt(item.getDomainCount())).sum());
        return overview;
    }

    public Long triggerManualRefresh() {
        recoverStaleRunningTasks();
        DnsLocationRefreshTask running = getRunningTask();
        if (running != null) {
            return running.getId();
        }
        DnsLocationRefreshTask task = createTask(TRIGGER_MANUAL);
        dashboardRefreshExecutor.execute(() -> refreshTask(task.getId()));
        return task.getId();
    }

    @Scheduled(cron = "0 0 0/3 * * ?")
    public void scheduleRefresh() {
        log.info("[DNS位置统计] 定时刷新调度开始: action=schedule_refresh");
        recoverStaleRunningTasks();
        if (getRunningTask() != null) {
            log.info("[DNS位置统计] 定时刷新调度跳过: action=schedule_refresh, reason=task_already_running");
            return;
        }
        DnsLocationRefreshTask task = createTask(TRIGGER_SCHEDULED);
        dashboardRefreshExecutor.execute(() -> refreshTask(task.getId()));
        log.info("[DNS位置统计] 定时刷新调度结束: action=schedule_refresh, status=submitted, taskId={}", task.getId());
    }

    public void refreshTask(Long taskId) {
        DnsLocationRefreshTask task = refreshTaskMapper.selectById(taskId);
        if (task == null) {
            return;
        }
        try {
            log.info("[DNS位置统计] 刷新任务开始: taskId={}, triggerType={}", task.getId(), task.getTriggerType());
            markRunning(task, "开始刷新DNS地理统计");
            if (!isTaskStillRunning(task.getId())) {
                log.info("[DNS位置统计] 刷新任务跳过: taskId={}, reason=task_no_longer_running", task.getId());
                return;
            }
            Map<Long, Subdomain> subdomainMap = new HashMap<>();
            Map<String, AggregationBucket> bucketMap = new LinkedHashMap<>();
            Map<String, LocationResolved> lookupCache = new HashMap<>();
            log.info("[DNS位置统计] 步骤开始: 统计启用中的DNS记录总数, taskId={}", task.getId());
            int total = countEnabledRecords();
            log.info("[DNS位置统计] 步骤结束: 统计启用中的DNS记录总数, taskId={}, totalRecords={}", task.getId(), total);
            updateProgress(task, 0, total, 0, "正在扫描DNS记录");
            long currentId = 0L;
            int processed = 0;
            int attemptedLocationLookups = 0;
            int successfulLocationLookups = 0;
            log.info("[DNS位置统计] 步骤开始: 扫描DNS记录并聚合属地, taskId={}, pageSize={}", task.getId(), PAGE_SIZE);
            while (true) {
                LambdaQueryWrapper<DnsRecord> query = new LambdaQueryWrapper<DnsRecord>()
                        .gt(DnsRecord::getId, currentId)
                        .eq(DnsRecord::getDeleted, 0)
                        .eq(DnsRecord::getStatus, 1)
                        .orderByAsc(DnsRecord::getId)
                        .last("limit " + PAGE_SIZE);
                List<DnsRecord> records = dnsRecordMapper.selectList(query);
                if (records.isEmpty()) {
                    break;
                }
                log.info("[DNS位置统计] 扫描分页开始: taskId={}, currentId={}, batchSize={}", task.getId(), currentId, records.size());
                preloadSubdomains(records, subdomainMap);
                for (DnsRecord record : records) {
                    currentId = record.getId();
                    processed++;
                    Subdomain subdomain = subdomainMap.get(record.getSubdomainId());
                    if (subdomain == null || subdomain.getStatus() == null || subdomain.getStatus() != 1) {
                        continue;
                    }
                    String category = classifyRecordCategory(record);
                    Set<String> ips = resolveRecordIps(record);
                    for (String ip : ips) {
                        if (StrUtil.isBlank(ip)) {
                            continue;
                        }
                        if (!lookupCache.containsKey(ip)) {
                            attemptedLocationLookups++;
                            LocationResolved detail = lookupWithRateLimit(ip);
                            lookupCache.put(ip, detail);
                            if (detail != null && detail.valid()) {
                                successfulLocationLookups++;
                            }
                        }
                        LocationResolved detail = lookupCache.get(ip);
                        if (detail == null || !detail.valid()) {
                            continue;
                        }
                        String key = detail.locationKey();
                        AggregationBucket bucket = bucketMap.get(key);
                        if (bucket == null) {
                            bucket = new AggregationBucket(detail);
                            bucketMap.put(key, bucket);
                        }
                        bucket.ips.add(ip);
                        bucket.domains.add(subdomain.getFullDomain());
                        bucket.markIpCategory(ip, category);
                    }
                    if (processed % 50 == 0 || processed == total) {
                        if (!isTaskStillRunning(task.getId())) {
                            log.info("[DNS位置统计] 刷新任务中止: taskId={}, reason=task_no_longer_running, processed={}", task.getId(), processed);
                            return;
                        }
                        updateProgress(task, processed, total, successfulLocationLookups, "已扫描 " + processed + " / " + total + " 条记录");
                    }
                }
                log.info("[DNS位置统计] 扫描分页结束: taskId={}, processed={}, attemptedLookups={}, successfulLookups={}, locations={}", task.getId(), processed, attemptedLocationLookups, successfulLocationLookups, bucketMap.size());
            }
            log.info("[DNS位置统计] 步骤结束: 扫描DNS记录并聚合属地, taskId={}, processed={}, attemptedLookups={}, successfulLookups={}, locations={}", task.getId(), processed, attemptedLocationLookups, successfulLocationLookups, bucketMap.size());
            if (!isTaskStillRunning(task.getId())) {
                log.info("[DNS位置统计] 刷新任务跳过收尾: taskId={}, reason=task_no_longer_running", task.getId());
                return;
            }
            task.setResolvedIps(successfulLocationLookups);
            task.setLocationCount(bucketMap.size());
            task.setProcessedRecords(processed);
            if (attemptedLocationLookups > 0 && successfulLocationLookups == 0) {
                log.warn("[DNS位置统计] 刷新任务结束: taskId={}, status=failed, processed={}, attemptedLookups={}, successfulLookups=0, reason=all_ip_location_lookups_failed", task.getId(), processed, attemptedLocationLookups);
                markFailedWithoutReplacingSnapshot(task, processed, total, "IP 属地查询全部失败，保留旧统计数据");
                return;
            }
            log.info("[DNS位置统计] 步骤开始: 写入位置统计快照, taskId={}, bucketCount={}", task.getId(), bucketMap.size());
            replaceSnapshot(task, bucketMap);
            log.info("[DNS位置统计] 步骤结束: 写入位置统计快照, taskId={}, bucketCount={}", task.getId(), bucketMap.size());
            task.setStatus(STATUS_SUCCESS);
            task.setFinishedAt(LocalDateTime.now());
            task.setLastSuccessAt(task.getFinishedAt());
            task.setNextRunAt(task.getFinishedAt().plusHours(3));
            task.setResolvedIps(successfulLocationLookups);
            task.setLocationCount(bucketMap.size());
            task.setProcessedRecords(processed);
            task.setProgressPercent(new BigDecimal("100.00"));
            task.setMessage("刷新完成，共 " + bucketMap.size() + " 个地理落点");
            appendLog(task, task.getMessage());
            refreshTaskMapper.updateById(task);
            log.info("[DNS位置统计] 步骤开始: 清理历史快照, taskId={}", task.getId());
            cleanupHistoricalSnapshots(task.getId());
            log.info("[DNS位置统计] 步骤结束: 清理历史快照, taskId={}", task.getId());
            evictOverviewCache();
            log.info("[DNS位置统计] 刷新任务结束: taskId={}, status=success, processed={}, attemptedLookups={}, successfulLookups={}, locations={}", task.getId(), processed, attemptedLocationLookups, successfulLocationLookups, bucketMap.size());
        } catch (Exception ex) {
            log.error("Failed to refresh dns location dashboard", ex);
            task.setStatus(STATUS_FAILED);
            task.setFinishedAt(LocalDateTime.now());
            task.setErrorMessage(StrUtil.maxLength(ex.getMessage(), 900));
            task.setMessage("刷新失败");
            appendLog(task, "刷新失败: " + ex.getMessage());
            refreshTaskMapper.updateById(task);
            evictOverviewCache();
            log.error("[DNS位置统计] 刷新任务结束: taskId={}, status=failed, reason={}", task.getId(), ex.getMessage(), ex);
        }
    }

    private void preloadSubdomains(List<DnsRecord> records, Map<Long, Subdomain> subdomainMap) {
        Set<Long> ids = new HashSet<>();
        for (DnsRecord record : records) {
            if (!subdomainMap.containsKey(record.getSubdomainId())) {
                ids.add(record.getSubdomainId());
            }
        }
        if (ids.isEmpty()) {
            return;
        }
        List<Subdomain> subdomains = subdomainMapper.selectList(new LambdaQueryWrapper<Subdomain>().in(Subdomain::getId, ids));
        for (Subdomain subdomain : subdomains) {
            subdomainMap.put(subdomain.getId(), subdomain);
        }
    }

    private int countEnabledRecords() {
        Long count = dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getDeleted, 0)
                .eq(DnsRecord::getStatus, 1));
        return count == null ? 0 : count.intValue();
    }

    private Set<String> resolveRecordIps(DnsRecord record) {
        String type = record.getRecordType() == null ? "" : record.getRecordType().trim().toUpperCase(Locale.ROOT);
        String value = record.getRecordValue() == null ? "" : record.getRecordValue().trim();
        if (StrUtil.isBlank(value)) {
            return Collections.emptySet();
        }
        if ("A".equals(type) || "AAAA".equals(type)) {
            return Set.of(value.replace("[", "").replace("]", ""));
        }
        if ("MX".equals(type)) {
            return resolveDomainToIps(extractMxTarget(value));
        }
        if ("CNAME".equals(type) || "NS".equals(type)) {
            return resolveDomainToIps(value);
        }
        if ("SRV".equals(type)) {
            String[] parts = value.split("\\s+");
            if (parts.length == 4) {
                return resolveDomainToIps(parts[3]);
            }
        }
        return Collections.emptySet();
    }

    private String classifyRecordCategory(DnsRecord record) {
        String type = record.getRecordType() == null ? "" : record.getRecordType().trim().toUpperCase(Locale.ROOT);
        String host = record.getHostRecord() == null ? "" : record.getHostRecord().trim().toLowerCase(Locale.ROOT);
        if ("TXT".equals(type)) {
            return CATEGORY_TXT;
        }
        if ("NS".equals(type)) {
            return CATEGORY_NS;
        }
        if ("MX".equals(type) || "SPF".equals(type) || host.contains("mail") || host.startsWith("smtp") || host.startsWith("imap") || host.startsWith("pop")) {
            return CATEGORY_MAIL;
        }
        if ("A".equals(type) || "AAAA".equals(type) || "CNAME".equals(type) || "SRV".equals(type)) {
            return CATEGORY_WEBSITE;
        }
        return CATEGORY_OTHER;
    }

    private Set<String> resolveDomainToIps(String domain) {
        String normalizedDomain = normalizeDomain(domain);
        if (StrUtil.isBlank(normalizedDomain)) {
            return Collections.emptySet();
        }
        Set<String> cachedIps = getCachedResolvedIps(normalizedDomain);
        if (cachedIps != null) {
            return cachedIps;
        }
        try {
            Future<Set<String>> future = DNS_LOOKUP_EXECUTOR.submit(() -> {
                InetAddress[] addresses = InetAddress.getAllByName(normalizedDomain);
                Set<String> result = new LinkedHashSet<>();
                for (InetAddress address : addresses) {
                    result.add(address.getHostAddress());
                }
                return result;
            });
            Set<String> resolved = future.get(DNS_LOOKUP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            return cacheResolvedIps(normalizedDomain, resolved);
        } catch (TimeoutException ex) {
            log.warn("[DNS位置统计] 域名解析超时: domain={}", normalizedDomain);
            return cacheResolvedIps(normalizedDomain, Collections.emptySet());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return cacheResolvedIps(normalizedDomain, Collections.emptySet());
        } catch (ExecutionException ex) {
            return cacheResolvedIps(normalizedDomain, Collections.emptySet());
        } catch (Exception ex) {
            return cacheResolvedIps(normalizedDomain, Collections.emptySet());
        }
    }

    private String extractMxTarget(String value) {
        if (StrUtil.isBlank(value)) {
            return "";
        }
        String trimmed = value.trim();
        String[] parts = trimmed.split("\\s+");
        if (parts.length >= 2 && parts[0].matches("\\d+")) {
            return parts[parts.length - 1];
        }
        return trimmed;
    }

    private String normalizeDomain(String domain) {
        if (StrUtil.isBlank(domain)) {
            return "";
        }
        String normalized = domain.trim().toLowerCase(Locale.ROOT);
        if (normalized.endsWith(".")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    @SuppressWarnings("unchecked")
    private Set<String> getCachedResolvedIps(String normalizedDomain) {
        Cache cache = cacheManager.getCache(RedisCacheConfig.DNS_DOMAIN_RESOLVE_CACHE);
        if (cache == null) {
            return null;
        }
        Cache.ValueWrapper wrapper = cache.get(normalizedDomain);
        if (wrapper == null) {
            return null;
        }
        Object value = wrapper.get();
        if (value instanceof Set<?>) {
            return new LinkedHashSet<>((Set<String>) value);
        }
        if (value instanceof List<?>) {
            List<?> list = (List<?>) value;
            Set<String> result = new LinkedHashSet<>();
            for (Object item : list) {
                if (item != null) {
                    result.add(String.valueOf(item));
                }
            }
            return result;
        }
        return null;
    }

    private Set<String> cacheResolvedIps(String normalizedDomain, Set<String> ips) {
        Set<String> result = new LinkedHashSet<>(ips);
        Cache cache = cacheManager.getCache(RedisCacheConfig.DNS_DOMAIN_RESOLVE_CACHE);
        if (cache != null) {
            cache.put(normalizedDomain, result);
        }
        return result;
    }

    private synchronized LocationResolved lookupWithRateLimit(String ip) {
        boolean cached = ipLocationService.hasCachedLocation(ip);
        if (cached) {
            // log.info("[DNS位置统计] IP属地缓存命中，跳过限速等待: ip={}", ip);
            IpLocationService.LocationDetail detail = ipLocationService.resolveLocationDetail(ip);
            if (detail != null && detail.valid()) {
                return new LocationResolved(detail);
            }
            return null;
        }
        if (!cached) {
            try {
                Thread.sleep(LOOKUP_INTERVAL_MILLIS);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
        for (int i = 0; i < 2; i++) {
            IpLocationService.LocationDetail detail = ipLocationService.resolveLocationDetail(ip);
            if (detail != null && detail.valid()) {
                return new LocationResolved(detail);
            }
            try {
                Thread.sleep(400L * (i + 1));
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return null;
    }

    @Transactional(rollbackFor = Exception.class)
    protected void replaceSnapshot(DnsLocationRefreshTask task, Map<String, AggregationBucket> bucketMap) {
        List<DnsLocationStat> entities = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (AggregationBucket bucket : bucketMap.values()) {
            DnsLocationStat stat = new DnsLocationStat();
            stat.setId(IdWorker.getId());
            stat.setTaskId(task.getId());
            stat.setLocationKey(bucket.detail.locationKey());
            stat.setCountry(bucket.detail.country);
            stat.setProvince(bucket.detail.province);
            stat.setCity(bucket.detail.city);
            stat.setDistrict(bucket.detail.district);
            stat.setIsp(bucket.detail.isp);
            stat.setLocationLabel(bucket.detail.label);
            stat.setLongitude(BigDecimal.valueOf(bucket.detail.lon));
            stat.setLatitude(BigDecimal.valueOf(bucket.detail.lat));
            stat.setIpCount(bucket.ips.size());
            stat.setDomainCount(bucket.domains.size());
            stat.setDomainSamples(String.join(",", bucket.sampleDomains()));
            stat.setWebsiteRecordCount(bucket.getWebsiteRecordCount());
            stat.setMailRecordCount(bucket.getMailRecordCount());
            stat.setTxtRecordCount(bucket.getTxtRecordCount());
            stat.setNsRecordCount(bucket.getNsRecordCount());
            stat.setOtherRecordCount(bucket.getOtherRecordCount());
            stat.setCreatedAt(now);
            stat.setUpdatedAt(now);
            entities.add(stat);
        }
        if (entities.isEmpty()) {
            return;
        }
        for (int index = 0; index < entities.size(); index += SNAPSHOT_INSERT_BATCH_SIZE) {
            List<DnsLocationStat> batch = entities.subList(index, Math.min(index + SNAPSHOT_INSERT_BATCH_SIZE, entities.size()));
            locationStatMapper.insertBatch(batch);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    protected void cleanupHistoricalSnapshots(Long taskId) {
        if (taskId == null) {
            return;
        }
        locationStatMapper.deleteByTaskIdNot(taskId);
    }

    private void markRunning(DnsLocationRefreshTask task, String message) {
        task.setStatus(STATUS_RUNNING);
        task.setStartedAt(LocalDateTime.now());
        task.setFinishedAt(null);
        task.setProgressPercent(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        task.setMessage(message);
        appendLog(task, message);
        refreshTaskMapper.updateById(task);
    }

    private void updateProgress(DnsLocationRefreshTask task, int processed, int total, int resolvedIps, String message) {
        task.setProcessedRecords(processed);
        task.setTotalRecords(total);
        task.setResolvedIps(resolvedIps);
        task.setMessage(message);
        double percent = total <= 0 ? 0D : processed * 100D / total;
        task.setProgressPercent(BigDecimal.valueOf(percent).setScale(2, RoundingMode.HALF_UP));
        appendLog(task, message);
        refreshTaskMapper.updateById(task);
    }

    private void appendLog(DnsLocationRefreshTask task, String message) {
        List<String> lines = splitLogs(task.getLogText());
        lines.add(LocalDateTime.now() + "  " + message);
        if (lines.size() > MAX_LOG_LINES) {
            lines = new ArrayList<>(lines.subList(lines.size() - MAX_LOG_LINES, lines.size()));
        }
        task.setLogText(String.join("\n", lines));
    }

    private void markFailedWithoutReplacingSnapshot(DnsLocationRefreshTask task, int processed, int total, String message) {
        task.setStatus(STATUS_FAILED);
        task.setFinishedAt(LocalDateTime.now());
        task.setTotalRecords(total);
        task.setProcessedRecords(processed);
        task.setProgressPercent(new BigDecimal("100.00"));
        task.setErrorMessage(message);
        task.setMessage("上次更新失败，展示历史数据");
        appendLog(task, message);
        refreshTaskMapper.updateById(task);
        evictOverviewCache();
    }

    protected void evictOverviewCache() {
        Cache cache = cacheManager.getCache(RedisCacheConfig.DNS_LOCATION_OVERVIEW_CACHE);
        if (cache != null) {
            cache.clear();
        }
        Cache adminOverviewCache = cacheManager.getCache(RedisCacheConfig.ADMIN_DASHBOARD_OVERVIEW_CACHE);
        if (adminOverviewCache != null) {
            adminOverviewCache.clear();
        }
    }

    private DnsLocationRefreshTask createTask(int triggerType) {
        DnsLocationRefreshTask task = new DnsLocationRefreshTask();
        task.setTriggerType(triggerType);
        task.setStatus(STATUS_PENDING);
        task.setNextRunAt(LocalDateTime.now().plusHours(3));
        task.setTotalRecords(0);
        task.setResolvedIps(0);
        task.setLocationCount(0);
        task.setProcessedRecords(0);
        task.setProgressPercent(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        task.setMessage(triggerType == TRIGGER_MANUAL ? "等待手动刷新执行" : "等待定时刷新执行");
        task.setLogText(task.getMessage());
        refreshTaskMapper.insert(task);
        return task;
    }

    private DnsLocationRefreshTask getLatestTask() {
        return refreshTaskMapper.selectOne(new LambdaQueryWrapper<DnsLocationRefreshTask>().orderByDesc(DnsLocationRefreshTask::getId).last("limit 1"));
    }

    private DnsLocationRefreshTask getLatestSuccessTask() {
        return refreshTaskMapper.selectOne(new LambdaQueryWrapper<DnsLocationRefreshTask>()
                .eq(DnsLocationRefreshTask::getStatus, STATUS_SUCCESS)
                .orderByDesc(DnsLocationRefreshTask::getId)
                .last("limit 1"));
    }

    private DnsLocationRefreshTask getRunningTask() {
        return refreshTaskMapper.selectOne(new LambdaQueryWrapper<DnsLocationRefreshTask>()
                .eq(DnsLocationRefreshTask::getStatus, STATUS_RUNNING)
                .orderByDesc(DnsLocationRefreshTask::getId)
                .last("limit 1"));
    }

    private void recoverStaleRunningTasks() {
        List<DnsLocationRefreshTask> runningTasks = refreshTaskMapper.selectList(new LambdaQueryWrapper<DnsLocationRefreshTask>()
                .eq(DnsLocationRefreshTask::getStatus, STATUS_RUNNING));
        if (runningTasks.isEmpty()) {
            return;
        }
        boolean recovered = false;
        for (DnsLocationRefreshTask task : runningTasks) {
            if (!isStaleRunningTask(task)) {
                continue;
            }
            markStaleTaskFailed(task);
            recovered = true;
        }
        if (recovered) {
            evictOverviewCache();
        }
    }

    private boolean isStaleRunningTask(DnsLocationRefreshTask task) {
        if (task == null || task.getStatus() == null || task.getStatus() != STATUS_RUNNING) {
            return false;
        }
        LocalDateTime reference = task.getUpdatedAt();
        if (reference == null) {
            reference = task.getStartedAt();
        }
        if (reference == null) {
            reference = task.getCreatedAt();
        }
        if (reference == null) {
            return true;
        }
        return reference.isBefore(LocalDateTime.now().minusMinutes(STALE_RUNNING_MINUTES));
    }

    private void markStaleTaskFailed(DnsLocationRefreshTask task) {
        task.setStatus(STATUS_FAILED);
        task.setFinishedAt(LocalDateTime.now());
        task.setErrorMessage("刷新任务长时间无进展，已自动终止（可能因服务重启或域名解析阻塞导致）");
        task.setMessage("上次更新失败，展示历史数据");
        appendLog(task, task.getErrorMessage());
        refreshTaskMapper.updateById(task);
        log.warn("[DNS位置统计] 过期运行任务已回收: taskId={}, processed={}, total={}, lastUpdatedAt={}",
                task.getId(), task.getProcessedRecords(), task.getTotalRecords(), task.getUpdatedAt());
    }

    private boolean isTaskStillRunning(Long taskId) {
        if (taskId == null) {
            return false;
        }
        DnsLocationRefreshTask current = refreshTaskMapper.selectById(taskId);
        return current != null && Objects.equals(current.getStatus(), STATUS_RUNNING);
    }

    private List<DnsLocationStat> loadLatestLocationStats(DnsLocationRefreshTask latestTask, DnsLocationRefreshTask latestSuccessTask) {
        DnsLocationRefreshTask snapshotTask = latestTask != null && latestTask.getStatus() != null && latestTask.getStatus() == STATUS_SUCCESS
                ? latestTask
                : latestSuccessTask;
        if (snapshotTask == null) {
            return Collections.emptyList();
        }
        return locationStatMapper.selectList(new LambdaQueryWrapper<DnsLocationStat>()
                .eq(DnsLocationStat::getTaskId, snapshotTask.getId())
                .orderByDesc(DnsLocationStat::getIpCount)
                .orderByDesc(DnsLocationStat::getDomainCount));
    }

    private List<AdminDashboardOverviewVO.NsHubPointVO> buildNsHubPoints() {
        List<RootDomain> rootDomains = rootDomainMapper.selectList(new LambdaQueryWrapper<RootDomain>()
                .eq(RootDomain::getStatus, 0));
        Map<String, LinkedHashSet<String>> nsRootDomainMap = new LinkedHashMap<>();
        for (RootDomain rootDomain : rootDomains) {
            if (rootDomain == null || StrUtil.isBlank(rootDomain.getNsServers())) {
                continue;
            }
            String rootDomainName = rootDomain.getDomain() == null ? "" : rootDomain.getDomain().trim().toLowerCase(Locale.ROOT);
            Arrays.stream(rootDomain.getNsServers().split("[,\\n\\r]+"))
                    .map(String::trim)
                    .filter(StrUtil::isNotBlank)
                    .map(this::normalizeDomain)
                    .filter(StrUtil::isNotBlank)
                    .forEach(nsHost -> nsRootDomainMap.computeIfAbsent(nsHost, key -> new LinkedHashSet<>()).add(rootDomainName));
        }
        List<AdminDashboardOverviewVO.NsHubPointVO> result = new ArrayList<>();
        long index = 0L;
        for (Map.Entry<String, LinkedHashSet<String>> entry : nsRootDomainMap.entrySet()) {
            AdminDashboardOverviewVO.NsHubPointVO hubPoint = resolveNsHubPoint(entry.getKey(), entry.getValue(), ++index);
            if (hubPoint != null) {
                result.add(hubPoint);
            }
        }
        return result;
    }

    private AdminDashboardOverviewVO.NsHubPointVO resolveNsHubPoint(String hostname, Set<String> rootDomains, long index) {
        Set<String> ips = resolveDomainToIps(hostname);
        LocationResolved detail = null;
        for (String ip : ips) {
            detail = lookupWithRateLimit(ip);
            if (detail != null && detail.valid()) {
                break;
            }
            detail = null;
        }
        if (detail == null || !detail.valid()) {
            log.debug("[DNS位置统计] NS服务器位置解析失败: hostname={}", hostname);
            return null;
        }
        AdminDashboardOverviewVO.NsHubPointVO vo = new AdminDashboardOverviewVO.NsHubPointVO();
        vo.setId("ns-hub-" + index);
        vo.setHostname(hostname);
        vo.setName("NS: " + hostname);
        vo.setCountry(detail.country);
        vo.setProvince(detail.province);
        vo.setCity(detail.city);
        vo.setIsp(detail.isp);
        vo.setLon(detail.lon);
        vo.setLat(detail.lat);
        vo.setRootDomains(new ArrayList<>(rootDomains));
        return vo;
    }

    private List<AdminDashboardOverviewVO.GeoPointVO> convertGeoPoints(List<DnsLocationStat> stats) {
        List<AdminDashboardOverviewVO.GeoPointVO> result = new ArrayList<>();
        AtomicLong index = new AtomicLong(0);
        for (DnsLocationStat item : stats) {
            AdminDashboardOverviewVO.GeoPointVO vo = new AdminDashboardOverviewVO.GeoPointVO();
            vo.setId(String.valueOf(index.incrementAndGet()));
            vo.setName(item.getLocationLabel());
            vo.setCountry(item.getCountry());
            vo.setProvince(item.getProvince());
            vo.setCity(item.getCity());
            vo.setIsp(item.getIsp());
            vo.setLon(item.getLongitude().doubleValue());
            vo.setLat(item.getLatitude().doubleValue());
            vo.setIpCount(defaultInt(item.getIpCount()));
            vo.setDomainCount(defaultInt(item.getDomainCount()));
            vo.setDomainSamples(splitSamples(item.getDomainSamples()));
            vo.setWebsiteRecordCount(defaultInt(item.getWebsiteRecordCount()));
            vo.setMailRecordCount(defaultInt(item.getMailRecordCount()));
            vo.setTxtRecordCount(defaultInt(item.getTxtRecordCount()));
            vo.setNsRecordCount(defaultInt(item.getNsRecordCount()));
            vo.setOtherRecordCount(defaultInt(item.getOtherRecordCount()));
            result.add(vo);
        }
        return result;
    }

    private List<String> splitSamples(String value) {
        if (StrUtil.isBlank(value)) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(value.split(",")));
    }

    private List<String> splitLogs(String value) {
        if (StrUtil.isBlank(value)) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(value.split("\\n")));
    }

    private int defaultInt(Integer value) {
        return value == null ? 0 : value;
    }

    private int countDistinctIsp(List<DnsLocationStat> stats) {
        Set<String> isps = new LinkedHashSet<>();
        for (DnsLocationStat item : stats) {
            String isp = item.getIsp() == null ? "" : item.getIsp().trim();
            if (StrUtil.isBlank(isp) || "未知".equals(isp)) {
                continue;
            }
            isps.add(isp);
        }
        return isps.size();
    }

    private static Map<String, Integer> buildCategoryPriority() {
        Map<String, Integer> priority = new HashMap<>();
        priority.put(CATEGORY_NS, 1);
        priority.put(CATEGORY_WEBSITE, 2);
        priority.put(CATEGORY_MAIL, 3);
        priority.put(CATEGORY_TXT, 4);
        priority.put(CATEGORY_OTHER, 5);
        return Collections.unmodifiableMap(priority);
    }

    private static class AggregationBucket {
        private final LocationResolved detail;
        private final Set<String> ips = new LinkedHashSet<>();
        private final Set<String> domains = new LinkedHashSet<>();
        private final Map<String, String> ipCategoryMap = new HashMap<>();

        private AggregationBucket(LocationResolved detail) {
            this.detail = detail;
        }

        private void markIpCategory(String ip, String category) {
            String normalizedCategory = CATEGORY_PRIORITY.containsKey(category) ? category : CATEGORY_OTHER;
            String currentCategory = ipCategoryMap.get(ip);
            if (currentCategory == null || categoryPriority(normalizedCategory) < categoryPriority(currentCategory)) {
                ipCategoryMap.put(ip, normalizedCategory);
            }
        }

        private List<String> sampleDomains() {
            List<String> list = new ArrayList<>(domains);
            return list.size() <= MAX_SAMPLE_DOMAINS ? list : list.subList(0, MAX_SAMPLE_DOMAINS);
        }

        private int getWebsiteRecordCount() {
            return countIpsByCategory(CATEGORY_WEBSITE);
        }

        private int getMailRecordCount() {
            return countIpsByCategory(CATEGORY_MAIL);
        }

        private int getTxtRecordCount() {
            return countIpsByCategory(CATEGORY_TXT);
        }

        private int getNsRecordCount() {
            return countIpsByCategory(CATEGORY_NS);
        }

        private int getOtherRecordCount() {
            return countIpsByCategory(CATEGORY_OTHER);
        }

        private int countIpsByCategory(String category) {
            int count = 0;
            for (String mappedCategory : ipCategoryMap.values()) {
                if (category.equals(mappedCategory)) {
                    count++;
                }
            }
            return count;
        }

        private int categoryPriority(String category) {
            return CATEGORY_PRIORITY.getOrDefault(category, Integer.MAX_VALUE);
        }
    }

    private static class LocationResolved {
        private final String country;
        private final String province;
        private final String city;
        private final String district;
        private final String isp;
        private final String label;
        private final double lon;
        private final double lat;

        private LocationResolved(IpLocationService.LocationDetail detail) {
            this.country = detail.getCountry();
            this.province = detail.getProvince();
            this.city = detail.getCity();
            this.district = detail.getDistrict();
            this.isp = detail.getIsp();
            this.label = detail.getDisplayName();
            this.lon = detail.getLongitude();
            this.lat = detail.getLatitude();
        }

        private String locationKey() {
            return String.join("|", safe(country), safe(province), safe(city), safe(district), safe(isp));
        }

        private boolean valid() {
            return !Double.isNaN(lon) && !Double.isNaN(lat);
        }

        private static String safe(String value) {
            return value == null ? "" : value.trim();
        }
    }
}
