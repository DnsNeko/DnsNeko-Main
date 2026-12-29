package com.dnsneko.backend.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.constant.DomainStatusConstants;
import com.dnsneko.backend.dto.ContentReviewSettingsUpdateRequest;
import com.dnsneko.backend.entity.Admin;
import com.dnsneko.backend.entity.ContentReviewTask;
import com.dnsneko.backend.entity.ContentScanHit;
import com.dnsneko.backend.entity.ContentScanRecord;
import com.dnsneko.backend.entity.DnsRecord;
import com.dnsneko.backend.entity.Message;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.entity.SystemConfig;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.entity.UserMessage;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.AdminMapper;
import com.dnsneko.backend.mapper.ContentReviewTaskMapper;
import com.dnsneko.backend.mapper.ContentScanHitMapper;
import com.dnsneko.backend.mapper.ContentScanRecordMapper;
import com.dnsneko.backend.mapper.DnsRecordMapper;
import com.dnsneko.backend.mapper.MessageMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.mapper.SystemConfigMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.mapper.UserMessageMapper;
import com.dnsneko.backend.vo.ContentReviewStatusVO;
import com.dnsneko.backend.vo.ContentReviewTaskVO;
import com.dnsneko.backend.vo.ContentScanHitVO;
import com.dnsneko.backend.vo.ContentScanRecordVO;
import lombok.RequiredArgsConstructor;
import org.apache.hc.client5.http.auth.AuthScope;
import org.apache.hc.client5.http.auth.UsernamePasswordCredentials;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.auth.BasicCredentialsProvider;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.routing.DefaultProxyRoutePlanner;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpHeaders;
import org.apache.hc.core5.http.HttpHost;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.apache.hc.core5.util.TimeValue;
import org.apache.hc.core5.util.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigInteger;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static java.time.LocalDateTime.now;

@Service
@RequiredArgsConstructor
public class ContentReviewService {

    private static final Logger log = LoggerFactory.getLogger(ContentReviewService.class);
    private static final int TASK_CLAIM_BATCH_SIZE = 5;
    private static final long TASK_PROGRESS_FLUSH_INTERVAL_MILLIS = 1000L;
    private static final long PLACEHOLDER_PAGE_MAX_BYTES = 3L * 1024L;
    private static final List<Integer> CONTENT_REVIEW_ERROR_RESULTS = List.of(2, 3);
    private static final List<String> DEFAULT_PAGE_MARKERS = List.of(
            "welcome to nginx",
            "welcome to openresty",
            "welcome to tengine",
            "welcome to apache",
            "apache2 ubuntu default page",
            "it works!",
            "404 not found",
            "恭喜，站点创建成功",
            "恭喜,站点创建成功",
            "站点创建成功",
            "正在跳转",
            "页面跳转中",
            "正在跳转中"
    );
    private static final List<String> FETCH_FAILURE_MARKERS = List.of(
            "webpage not available",
            "the webpage could not be loaded",
            "could not resolve host",
            "proxy error",
            "error creating ext request",
            "destination host connect timeout",
            "err_name_not_resolved",
            "err_connection_timed_out",
            "err_connection_refused",
            "err_tunnel_connection_failed"
    );

    private static final String USER_CONTENT_REVIEW_VIOLATION_MAIL_EVENT = "content_review_violation_notice";
    private static final String ADMIN_CONTENT_REVIEW_SUSPICIOUS_MAIL_EVENT = "admin_content_review_suspicious_notice";
    private static final String ADMIN_CONTENT_REVIEW_VIOLATION_MAIL_EVENT = "admin_content_review_violation_notice";

    private static final Pattern LINK_PATTERN = Pattern.compile("href\\s*=\\s*\"([^\"]+)\"|href\\s*=\\s*'([^']+)'", Pattern.CASE_INSENSITIVE);
    private static final Pattern TAG_PATTERN = Pattern.compile("<[^>]+>");
    private static final Pattern TITLE_PATTERN = Pattern.compile("<title>(.*?)</title>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern SCRIPT_PATTERN = Pattern.compile("<script\\b[^>]*>.*?</script>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern STYLE_PATTERN = Pattern.compile("<style\\b[^>]*>.*?</style>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern NOSCRIPT_PATTERN = Pattern.compile("<noscript\\b[^>]*>.*?</noscript>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern SVG_PATTERN = Pattern.compile("<svg\\b[^>]*>.*?</svg>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern COMMENT_PATTERN = Pattern.compile("<!--.*?-->", Pattern.DOTALL);
    private static final long CONFIG_CACHE_MILLIS = 3000L;

    private final ContentReviewTaskMapper contentReviewTaskMapper;
    private final ContentScanRecordMapper contentScanRecordMapper;
    private final ContentScanHitMapper contentScanHitMapper;
    private final SubdomainMapper subdomainMapper;
    private final DnsRecordMapper dnsRecordMapper;
    private final SystemConfigMapper systemConfigMapper;
    private final UserMapper userMapper;
    private final AdminMapper adminMapper;
    private final MessageMapper messageMapper;
    private final UserMessageMapper userMessageMapper;
    private final MailService mailService;
    private final DnsSyncService dnsSyncService;
    private final ContentReviewAsyncService contentReviewAsyncService;
    private final NotificationPreferenceService notificationPreferenceService;
    private final WhoisCacheService whoisCacheService;
    private final Map<String, CachedConfigValue> configCache = new ConcurrentHashMap<>();

    public ContentReviewStatusVO getStatus(LocalDate startDate, LocalDate endDate) {
        LocalDate from = startDate == null ? LocalDate.now().minusDays(2) : startDate;
        LocalDate to = endDate == null ? LocalDate.now() : endDate;
        LocalDateTime fromTime = from.atStartOfDay();
        LocalDateTime toTime = to.plusDays(1).atStartOfDay();

        List<ContentReviewTask> tasks = contentReviewTaskMapper.selectList(new LambdaQueryWrapper<ContentReviewTask>()
                .orderByAsc(ContentReviewTask::getTaskStatus)
                .orderByDesc(ContentReviewTask::getQueuedAt)
                .last("limit 50"));
        List<Long> subdomainIds = tasks.stream().map(ContentReviewTask::getSubdomainId).filter(Objects::nonNull).distinct().toList();
        Map<Long, Subdomain> subdomainMap = subdomainIds.isEmpty() ? Map.of() : subdomainMapper.selectBatchIds(subdomainIds).stream()
                .collect(Collectors.toMap(Subdomain::getId, item -> item));

        Map<String, Object> summary = defaultMap(contentScanRecordMapper.aggregateStatusSummary(fromTime, toTime));
        List<Map<String, Object>> statistics = buildStatistics(from, to, contentScanRecordMapper.aggregateDailyStatistics(fromTime, toTime));

        int runningTaskCount = (int) tasks.stream().filter(this::isTaskInProgress).count();
        int pendingTaskCount = (int) tasks.stream().filter(task -> !Objects.equals(task.getTaskStatus(), 1)
                && (Objects.equals(task.getTaskStatus(), 0)
                || (task.getStartedAt() == null && task.getFinishedAt() == null))).count();

        double progressPercent = calculateProgress(tasks);

        ContentReviewStatusVO vo = new ContentReviewStatusVO();
        vo.setScannerEnabled(getBoolean("content_review_enabled", false) ? 1 : 0);
        vo.setRuntimeStatus(getRuntimeStatus(progressPercent));
        vo.setRunningTaskCount(runningTaskCount);
        vo.setPendingTaskCount(pendingTaskCount);
        vo.setProgressPercent(progressPercent);
        vo.setEstimatedRemainingSeconds(estimateRemainingSeconds(pendingTaskCount));
        ContentReviewTask currentTask = tasks.stream()
                .filter(this::isTaskInProgress)
                .min(Comparator.comparing((ContentReviewTask task) -> !Objects.equals(task.getTaskStatus(), 1))
                        .thenComparing(ContentReviewTask::getQueuedAt, Comparator.nullsLast(LocalDateTime::compareTo))
                        .thenComparing(ContentReviewTask::getStartedAt, Comparator.nullsLast(LocalDateTime::compareTo)))
                .orElse(null);
        if (currentTask != null) {
            Subdomain currentSubdomain = subdomainMap.get(currentTask.getSubdomainId());
            vo.setCurrentDomain(currentSubdomain != null ? currentSubdomain.getFullDomain() : null);
            vo.setCurrentUrl(resolveCurrentTaskUrl(currentTask, currentSubdomain));
        }
        vo.setRecentScannedDomainCount(asLong(summary.get("recentScannedDomainCount")));
        vo.setRecentScannedPageCount(asLong(summary.get("recentScannedPageCount")));
        vo.setRecentPassCount(asLong(summary.get("recentPassCount")));
        vo.setRecentErrorCount(asLong(summary.get("recentErrorCount")));
        vo.setRecentSuspiciousCount(asLong(summary.get("recentSuspiciousCount")));
        vo.setRecentViolationCount(asLong(summary.get("recentViolationCount")));
        vo.setRecentTrafficBytes(asLong(summary.get("recentTrafficBytes")));
        vo.setStatistics(statistics);
        vo.setTasks(resolveVisibleTasks(tasks).stream().map(task -> toTaskVO(task, subdomainMap.get(task.getSubdomainId()))).toList());
        return vo;
    }

    public IPage<ContentScanRecordVO> getRecordPage(int page, int size, String keyword, Integer result, Integer pendingOnly,
                                                    LocalDate startDate, LocalDate endDate) {
        Page<ContentScanRecord> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<ContentScanRecord> query = new LambdaQueryWrapper<>();
        LocalDate from = startDate;
        LocalDate to = endDate;
        if (from != null) {
            query.ge(ContentScanRecord::getScanTime, from.atStartOfDay());
        }
        if (to != null) {
            query.lt(ContentScanRecord::getScanTime, to.plusDays(1).atStartOfDay());
        }
        if (result != null) {
            query.eq(ContentScanRecord::getScanResult, result);
        }
        if (pendingOnly != null && pendingOnly == 1) {
            query.ne(ContentScanRecord::getScanResult, 0).eq(ContentScanRecord::getHandled, 0);
        }
        if (StringUtils.hasText(keyword)) {
            List<Long> matchedUserIds = userMapper.selectList(new LambdaQueryWrapper<User>()
                            .like(User::getUsername, keyword)
                            .select(User::getId))
                    .stream()
                    .map(User::getId)
                    .filter(Objects::nonNull)
                    .toList();
            query.and(wrapper -> {
                wrapper.like(ContentScanRecord::getFullDomain, keyword)
                        .or().like(ContentScanRecord::getScanUrl, keyword)
                        .or().like(ContentScanRecord::getPlainTextContent, keyword);
                if (!matchedUserIds.isEmpty()) {
                    wrapper.or().in(ContentScanRecord::getUserId, matchedUserIds);
                }
            });
        }
        query.orderByDesc(ContentScanRecord::getScanTime);
        IPage<ContentScanRecord> resultPage = contentScanRecordMapper.selectPage(pageParam, query);
        Map<Long, User> userMap = loadUserMap(resultPage.getRecords());
        Map<Long, List<ContentScanHit>> hitMap = loadHitMap(resultPage.getRecords());
        return resultPage.convert(record -> toRecordVO(record, userMap, hitMap));
    }

    public Map<String, String> getSettings() {
        List<String> keys = contentReviewConfigKeys();
        return systemConfigMapper.selectList(new LambdaQueryWrapper<SystemConfig>().in(SystemConfig::getConfigKey, keys))
                .stream().collect(Collectors.toMap(SystemConfig::getConfigKey, SystemConfig::getConfigValue, (a, b) -> b, LinkedHashMap::new));
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateSettings(ContentReviewSettingsUpdateRequest request) {
        Map<String, String> values = new LinkedHashMap<>();
        int nsCrtRequestMode = nullSafe(request.getNsCrtRequestMode(), 1);
        int scanMode = nullSafe(request.getScanMode(), 1);
        values.put("content_review_timeout_seconds", String.valueOf(nullSafe(request.getScanTimeoutSeconds(), 15)));
        values.put("content_review_pass_record_retention", String.valueOf(nullSafe(request.getPassRecordRetentionPerSubdomain(), 20)));
        values.put("content_review_scan_mode", String.valueOf(scanMode));
        values.put("content_review_ns_scan_mode", String.valueOf(nullSafe(request.getNsScanMode(), 1)));
        values.put("content_review_ns_crt_request_mode", String.valueOf(nsCrtRequestMode));
        values.put("content_review_subdomain_prefixes", joinList(request.getSubdomainPrefixes()));
        values.put("content_review_operation_delay_seconds", String.valueOf(nullSafe(request.getOperationDelaySeconds(), 10)));
        values.put("content_review_ns_operation_delay_minutes", String.valueOf(nullSafe(request.getNsOperationDelayMinutes(), 5)));
        values.put("content_review_ns_delayed_rescan_enabled", toBooleanText(scanMode == 1 ? request.getNsDelayedRescanEnabled() : 0, false));
        values.put("content_review_regular_delayed_rescan_enabled", toBooleanText(scanMode == 1 ? request.getRegularDelayedRescanEnabled() : 0, false));
        values.put("content_review_ns_crt_proxy_enabled", toBooleanText(shouldEnableHttpModeProxy(nsCrtRequestMode) ? request.getNsCrtProxyEnabled() : 0, false));
        values.put("content_review_ns_crt_retry_count", String.valueOf(nullSafe(request.getNsCrtRetryCount(), 0)));
        values.put("content_review_ns_crt_max_domain_count", String.valueOf(nullSafe(request.getNsCrtMaxDomainCount(), 20)));
        values.put("content_review_min_task_count", String.valueOf(nullSafe(request.getMinTaskCount(), 3)));
        values.put("content_review_min_task_interval_seconds", String.valueOf(nullSafe(request.getMinTaskIntervalSeconds(), 10)));
        values.put("content_review_auto_paths", joinList(request.getAutoScanPaths()));
        values.put("content_review_suspicious_threshold", String.valueOf(nullSafe(request.getSuspiciousKeywordThreshold(), 1)));
        values.put("content_review_violation_threshold", String.valueOf(nullSafe(request.getViolationKeywordThreshold(), 2)));
        values.put("content_review_violation_action", String.valueOf(nullSafe(request.getViolationAction(), 0)));
        values.put("content_review_redirect_follow_enabled", toBooleanText(request.getRedirectFollowEnabled(), true));
        values.put("content_review_url_follow_enabled", toBooleanText(request.getUrlFollowEnabled(), false));
        values.put("content_review_max_url_follow_count", String.valueOf(nullSafe(request.getMaxUrlFollowCount(), 5)));
        values.put("content_review_redirect_max_count", String.valueOf(nullSafe(request.getRedirectMaxCount(), 3)));
        values.put("content_review_proxy_enabled", toBooleanText(request.getProxyEnabled(), false));
        values.put("content_review_proxy_provider", defaultText(request.getProxyProvider()));
        values.put("content_review_proxy_host", defaultText(request.getProxyHost()));
        values.put("content_review_proxy_port", String.valueOf(nullSafe(request.getProxyPort(), 0)));
        values.put("content_review_proxy_username", defaultText(request.getProxyUsername()));
        values.put("content_review_proxy_password", defaultText(request.getProxyPassword()));
        values.put("content_review_keywords", defaultText(request.getKeywordsText()));
        values.put("content_review_domain_whitelist", defaultText(request.getDomainWhitelistText()));
        upsertConfigs(values);
        configCache.clear();
    }

    @Transactional(rollbackFor = Exception.class)
    public void setScannerEnabled(boolean enabled) {
        upsertConfigs(Map.of("content_review_enabled", String.valueOf(enabled)));
        configCache.clear();
    }

    public boolean isScannerEnabled() {
        return getBoolean("content_review_enabled", false);
    }

    public boolean isAutoScheduleEnabled() {
        return isScannerEnabled() && getInt("content_review_scan_mode", 1) != 1;
    }

    public boolean hasRunnableTask() {
        if (!isScannerEnabled()) {
            return false;
        }
        return contentReviewTaskMapper.selectCount(new LambdaQueryWrapper<ContentReviewTask>()
                .eq(ContentReviewTask::getTaskStatus, 0)
                .le(ContentReviewTask::getNextScanAt, LocalDateTime.now())) > 0;
    }

    public Map<String, Object> testProxyRequest(ContentReviewSettingsUpdateRequest request) {
        String targetUrl = defaultText(request == null ? null : request.getProxyTestUrl()).trim();
        if (!StringUtils.hasText(targetUrl)) {
            throw new BusinessException(400, "请输入代理测试请求URL");
        }
        ProxyConfig proxyConfig = resolveProxyConfig(request);
        if (proxyConfig == null) {
            throw new BusinessException(400, "请先启用并正确配置代理");
        }
        try (CloseableHttpClient httpClient = buildHttpClient(proxyConfig)) {
            ScanPayload payload = fetchUrl(httpClient, targetUrl);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("requestUrl", targetUrl);
            result.put("finalUrl", payload.url());
            result.put("httpStatus", payload.httpStatus());
            result.put("title", payload.title());
            result.put("contentType", payload.contentType());
            result.put("size", payload.size());
            result.put("plainTextPreview", StrUtil.maxLength(defaultText(payload.plainText()), 1000));
            return result;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(500, "代理测试失败：" + StrUtil.maxLength(defaultText(ex.getMessage()), 200));
        }
    }

    public Map<String, Object> testCrtRequest(ContentReviewSettingsUpdateRequest request) {
        String domain = defaultText(request == null ? null : request.getCrtTestDomain()).trim().toLowerCase();
        if (!StringUtils.hasText(domain)) {
            throw new BusinessException(400, "请输入crt.sh测试域名");
        }
        int requestMode = nullSafe(request == null ? null : request.getNsCrtRequestMode(), 1);
        int maxDomainCount = Math.max(1, nullSafe(request == null ? null : request.getNsCrtMaxDomainCount(), 20));
        int configuredRetryCount = Math.max(0, nullSafe(request == null ? null : request.getNsCrtRetryCount(), 0));
        long startedAt = System.currentTimeMillis();
        log.info("开始执行crt.sh测试，domain={}, requestMode={}, retryCount={}, maxDomainCount={}",
                domain, requestMode, configuredRetryCount, maxDomainCount);
        CrtFetchResult fetchResult = fetchCrtShDomainsByMode(domain, requestMode, configuredRetryCount, maxDomainCount, request);
        List<CrtDomainCandidate> domains = fetchResult.domains();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("requestMode", requestMode);
        result.put("resolvedMode", fetchResult.resolvedMode());
        result.put("domain", domain);
        result.put("retryCount", configuredRetryCount);
        result.put("elapsedMs", System.currentTimeMillis() - startedAt);
        result.put("count", domains.size());
        result.put("items", domains.stream().limit(maxDomainCount).map(item -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("domain", item.domain());
            map.put("notBefore", item.notBefore());
            map.put("entryTimestamp", item.entryTimestamp());
            map.put("notAfter", item.notAfter());
            return map;
        }).toList());
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public void enqueueTaskForDnsChange(Long subdomainId, List<DnsRecord> changedRecords) {
        if (subdomainId == null || changedRecords == null || changedRecords.isEmpty()) {
            return;
        }
        if (!getBoolean("content_review_enabled", false)) {
            return;
        }
        if (getInt("content_review_scan_mode", 1) != 1) {
            return;
        }
        boolean nsTask = containsNsRecord(changedRecords);
        List<String> targetPrefixes = resolveTargetPrefixesForDnsChange(changedRecords);
        if (!nsTask && targetPrefixes.isEmpty()) {
            return;
        }
        LocalDateTime queuedAt = LocalDateTime.now();
        LocalDateTime nextScanAt = resolveNextScanAt(1, queuedAt, nsTask);
        if (nsTask) {
            enqueueTask(subdomainId, 1, false, List.of(), queuedAt, nextScanAt, true);
            if (getBoolean("content_review_ns_delayed_rescan_enabled", false)) {
                LocalDateTime delayedScanAt = queuedAt.plusMinutes(Math.max(0, getInt("content_review_ns_operation_delay_minutes", 5)) * 2L);
                enqueueTask(subdomainId, 1, true, List.of(), queuedAt, delayedScanAt, true);
            }
        }
        if (!targetPrefixes.isEmpty()) {
            enqueueTaskBatches(subdomainId, 1, targetPrefixes, false, queuedAt, nextScanAt);
        }
    }

  /**
   * 外部域名 DNS 变更触发内容审查（需同时开启内容审查与外部域名内容审查）
   */
    public void enqueueTaskForExternalDnsChange(Long externalDomainId, List<com.dnsneko.backend.entity.ExternalDnsRecord> changedRecords) {
        if (externalDomainId == null || changedRecords == null || changedRecords.isEmpty()) {
            return;
        }
        if (!getBoolean("content_review_enabled", false)) {
            return;
        }
        if (!getBoolean("external_domain_content_review_enabled", false)) {
            return;
        }
        if (getInt("content_review_scan_mode", 1) != 1) {
            return;
        }
        // 外部域名暂复用子域名任务队列需扩展表结构；当前仅更新外部域名内容检查标记
        log.info("External domain content review queued for externalDomainId={} records={}", externalDomainId, changedRecords.size());
    }

    @Transactional(rollbackFor = Exception.class)
    public void enqueueTask(Long subdomainId, Integer source, boolean force) {
        enqueueTask(subdomainId, source, force, List.of());
    }

    @Transactional(rollbackFor = Exception.class)
    public void enqueueTask(Long subdomainId, Integer source, boolean force, List<String> targetPrefixes) {
        LocalDateTime queuedAt = LocalDateTime.now();
        boolean nsTask = shouldCreateNsTask(subdomainId, null);
        LocalDateTime nextScanAt = resolveNextScanAt(source, queuedAt, nsTask);
        enqueueTask(subdomainId, source, force, targetPrefixes, queuedAt, nextScanAt, nsTask);
    }

    @Transactional(rollbackFor = Exception.class)
    public void enqueueManualTasksForSubdomain(Long subdomainId) {
        if (subdomainId == null) {
            return;
        }
        List<DnsRecord> records = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, subdomainId)
                .eq(DnsRecord::getDeleted, 0)
                .orderByAsc(DnsRecord::getId));
        if (records.isEmpty()) {
            enqueueTask(subdomainId, 9, true, List.of("@"), LocalDateTime.now(), LocalDateTime.now(), false);
            return;
        }
        List<String> targetPrefixes = resolveTargetPrefixesForDnsChange(records);
        if (!targetPrefixes.isEmpty()) {
            enqueueTaskBatches(subdomainId, 9, targetPrefixes, false, LocalDateTime.now(), LocalDateTime.now());
        }
        if (containsNsRecord(records)) {
            LocalDateTime queuedAt = LocalDateTime.now();
            LocalDateTime nextScanAt = resolveNextScanAt(9, queuedAt, true);
            enqueueTask(subdomainId, 9, true, List.of(), queuedAt, nextScanAt, true);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void enqueueTask(Long subdomainId, Integer source, boolean force, List<String> targetPrefixes, LocalDateTime queuedAt, LocalDateTime nextScanAt, boolean nsTask) {
        enqueueTask(subdomainId, source, force, targetPrefixes, queuedAt, nextScanAt, nsTask, 0);
    }

    @Transactional(rollbackFor = Exception.class)
    public void enqueueTask(Long subdomainId, Integer source, boolean force, List<String> targetPrefixes, LocalDateTime queuedAt, LocalDateTime nextScanAt, boolean nsTask, int retryCount) {
        Subdomain subdomain = subdomainMapper.selectById(subdomainId);
        if (subdomain == null || !Objects.equals(subdomain.getStatus(), DomainStatusConstants.NORMAL)) {
            return;
        }
        String mergedTargetPrefixes = nsTask ? "" : joinList(normalizePrefixes(targetPrefixes));
        ContentReviewTask sameTargetTask = contentReviewTaskMapper.selectOne(new LambdaQueryWrapper<ContentReviewTask>()
                .eq(ContentReviewTask::getSubdomainId, subdomainId)
                .eq(ContentReviewTask::getNsTask, nsTask ? 1 : 0)
                .eq(ContentReviewTask::getTargetPrefixes, mergedTargetPrefixes)
                .in(ContentReviewTask::getTaskStatus, List.of(0, 1))
                .last("limit 1"));
        if (sameTargetTask != null) {
            return;
        }
        if (!nsTask && !force) {
            ContentReviewTask mergeCandidate = contentReviewTaskMapper.selectOne(new LambdaQueryWrapper<ContentReviewTask>()
                    .eq(ContentReviewTask::getSubdomainId, subdomainId)
                    .eq(ContentReviewTask::getNsTask, 0)
                    .eq(ContentReviewTask::getTaskStatus, 0)
                    .last("limit 1"));
            if (mergeCandidate != null) {
                List<String> combinedPrefixes = mergePrefixes(splitCsv(mergeCandidate.getTargetPrefixes()), targetPrefixes);
                String combinedTargetPrefixes = joinList(combinedPrefixes);
                if (Objects.equals(combinedTargetPrefixes, mergeCandidate.getTargetPrefixes())) {
                    return;
                }
                if (existsActiveTaskWithSameTarget(subdomainId, false, combinedTargetPrefixes, mergeCandidate.getId())) {
                    return;
                }
                mergeCandidate.setTaskSource(source == null ? mergeCandidate.getTaskSource() : source);
                mergeCandidate.setTargetPrefixes(combinedTargetPrefixes);
                mergeCandidate.setQueuedAt(queuedAt);
                mergeCandidate.setNextScanAt(nextScanAt);
                mergeCandidate.setLastError(null);
                contentReviewTaskMapper.updateById(mergeCandidate);
                return;
            }
        }
        ContentReviewTask task = new ContentReviewTask();
        task.setSubdomainId(subdomainId);
        task.setNsTask(nsTask ? 1 : 0);
        task.setTaskStatus(0);
        task.setTaskSource(source == null ? 0 : source);
        task.setPriority(0);
        task.setRetryCount(Math.max(0, retryCount));
        task.setTargetPrefixes(mergedTargetPrefixes);
        task.setQueuedAt(queuedAt);
        task.setNextScanAt(nextScanAt);
        task.setScannedPages(0);
        task.setScannedBytes(0L);
        contentReviewTaskMapper.insert(task);
    }

    private void enqueueTaskBatches(Long subdomainId, Integer source, List<String> targetPrefixes, boolean force, LocalDateTime queuedAt, LocalDateTime nextScanAt) {
        List<String> normalizedPrefixes = normalizePrefixes(targetPrefixes);
        if (normalizedPrefixes.isEmpty()) {
            return;
        }
        for (int index = 0; index < normalizedPrefixes.size(); index += 20) {
            List<String> batch = normalizedPrefixes.subList(index, Math.min(index + 20, normalizedPrefixes.size()));
            enqueueTask(subdomainId, source, force, batch, queuedAt, nextScanAt, false);
        }
    }

    private boolean existsActiveTaskWithSameTarget(Long subdomainId, boolean nsTask, String targetPrefixes, Long excludeTaskId) {
        LambdaQueryWrapper<ContentReviewTask> wrapper = new LambdaQueryWrapper<ContentReviewTask>()
                .eq(ContentReviewTask::getSubdomainId, subdomainId)
                .eq(ContentReviewTask::getNsTask, nsTask ? 1 : 0)
                .eq(ContentReviewTask::getTargetPrefixes, defaultText(targetPrefixes))
                .in(ContentReviewTask::getTaskStatus, List.of(0, 1));
        if (excludeTaskId != null) {
            wrapper.ne(ContentReviewTask::getId, excludeTaskId);
        }
        return contentReviewTaskMapper.selectCount(wrapper) > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public void removeTask(Long taskId) {
        contentReviewTaskMapper.deleteById(taskId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void markRecordHandled(Long recordId, Long adminId) {
        ContentScanRecord record = contentScanRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException(404, "记录不存在");
        }
        record.setHandled(1);
        record.setHandledAdminId(adminId);
        record.setHandledAt(LocalDateTime.now());
        contentScanRecordMapper.updateById(record);
    }

    @Transactional(rollbackFor = Exception.class)
    public void scheduleMoreTasksIfNecessary() {
        boolean enabled = getBoolean("content_review_enabled", false);
        if (!enabled) {
            // log.info("[内容审查] 自动扫描调度跳过: reason=content_review_disabled");
            return;
        }
        int scanMode = getInt("content_review_scan_mode", 1);
        if (scanMode == 1) {
            log.info("[内容审查] 自动扫描调度跳过: reason=scan_mode_manual, scanMode={}", scanMode);
            return;
        }
        int minTaskCount = getInt("content_review_min_task_count", 3);
        long activeCount = contentReviewTaskMapper.selectCount(new LambdaQueryWrapper<ContentReviewTask>()
                .in(ContentReviewTask::getTaskStatus, List.of(0, 1)));
        if (activeCount >= minTaskCount) {
            log.info("[内容审查] 自动扫描调度跳过: reason=active_task_count_enough, activeCount={}, minTaskCount={}", activeCount, minTaskCount);
            return;
        }
        LocalDateTime nowTime = LocalDateTime.now();
        int minTaskIntervalSeconds = Math.max(0, getInt("content_review_min_task_interval_seconds", 10));
        LocalDateTime lastScheduledAt = getRuntimeDateTime("content_review_last_schedule_at");
        if (lastScheduledAt != null && lastScheduledAt.plusSeconds(minTaskIntervalSeconds).isAfter(nowTime)) {
            log.info("[内容审查] 自动扫描调度跳过: reason=min_task_interval_not_reached, lastScheduledAt={}, minTaskIntervalSeconds={}", lastScheduledAt, minTaskIntervalSeconds);
            return;
        }
        int need = (int) Math.max(0, minTaskCount - activeCount);
        if (need <= 0) {
            log.info("[内容审查] 自动扫描调度跳过: reason=no_additional_task_needed, activeCount={}, minTaskCount={}", activeCount, minTaskCount);
            return;
        }
        
        List<QueuedScanTarget> selected = scanMode == 3 
                ? chooseRandomCandidatesDb(need) 
                : chooseRoundRobinCandidatesDb(need);

        if (selected.isEmpty()) {
            log.info("[内容审查] 自动扫描调度结束: status=success, scheduledCount=0, reason=no_candidate_found, scanMode={}, need={}", scanMode, need);
            return;
        }
        log.info("[内容审查] 自动扫描调度入队开始: scanMode={}, need={}, selectedCount={}", scanMode, need, selected.size());
        for (QueuedScanTarget target : selected) {
            enqueueTask(target.subdomainId(), scanMode == 3 ? 3 : 2, false, target.targetPrefixes());
        }
        Map<String, String> runtimeValues = new LinkedHashMap<>();
        runtimeValues.put("content_review_last_schedule_at", nowTime.toString());
        if (scanMode == 2) {
            runtimeValues.put("content_review_round_robin_cursor", String.valueOf(selected.get(selected.size() - 1).recordId()));
        }
        upsertRuntimeStates(runtimeValues);
        log.info("[内容审查] 自动扫描调度结束: status=success, scheduledCount={}, scanMode={}, activeCountBefore={}, minTaskCount={}", selected.size(), scanMode, activeCount, minTaskCount);
    }

    @Transactional(rollbackFor = Exception.class)
    public void runNextTask() {
        boolean enabled = getBoolean("content_review_enabled", false);
        if (!enabled) {
            // log.info("[内容审查] 扫描任务执行跳过: reason=content_review_disabled");
            return;
        }
        List<ContentReviewTask> candidates = contentReviewTaskMapper.selectList(new LambdaQueryWrapper<ContentReviewTask>()
                .eq(ContentReviewTask::getTaskStatus, 0)
                .le(ContentReviewTask::getNextScanAt, LocalDateTime.now())
                .orderByAsc(ContentReviewTask::getQueuedAt)
                .last("limit " + TASK_CLAIM_BATCH_SIZE));
        if (candidates.isEmpty()) {
            return;
        }
        ClaimedTask claimedTask = null;
        for (ContentReviewTask candidate : candidates) {
            claimedTask = tryClaimTask(candidate);
            if (claimedTask != null) {
                break;
            }
        }
        if (claimedTask == null) {
            log.info("[内容审查] 扫描任务执行跳过: reason=no_claimable_task, candidateCount={}", candidates.size());
            return;
        }
        ContentReviewTask task = claimedTask.task();
        Subdomain subdomain = claimedTask.subdomain();
        if (task == null) {
            log.warn("[内容审查] 扫描任务执行跳过: reason=claimed_task_is_null");
            return;
        }
        log.info("[内容审查] 扫描任务执行领取成功: taskId={}, subdomainId={}, domain={}, nsTask={}, taskSource={}, retryCount={}",
                task.getId(),
                task.getSubdomainId(),
                subdomain == null ? null : subdomain.getFullDomain(),
                task.getNsTask(),
                task.getTaskSource(),
                task.getRetryCount());
        try {
            executeTask(task, subdomain);
        } catch (Exception ex) {
            log.error("[内容审查] 扫描任务执行失败: taskId={}, subdomainId={}, domain={}, reason={}",
                    task.getId(),
                    task.getSubdomainId(),
                    subdomain == null ? null : subdomain.getFullDomain(),
                    ex.getMessage(),
                    ex);
            task.setTaskStatus(3);
            task.setFinishedAt(LocalDateTime.now());
            task.setLastError(StrUtil.maxLength(ex.getMessage(), 480));
            contentReviewTaskMapper.updateById(task);
        }
    }

    private void executeTask(ContentReviewTask task, Subdomain subdomain) {
        if (isNsTask(task)) {
            log.info("[内容审查] NS扩展任务异步执行开始: taskId={}, subdomainId={}, domain={}",
                    task.getId(),
                    task.getSubdomainId(),
                    subdomain == null ? null : subdomain.getFullDomain());
            CompletableFuture.runAsync(() -> {
                try {
                    expandNsTask(task, subdomain);
                } catch (Exception ex) {
                    log.error("[内容审查] NS扩展任务异步执行失败: taskId={}, subdomainId={}, domain={}, reason={}",
                            task.getId(),
                            task.getSubdomainId(),
                            subdomain == null ? null : subdomain.getFullDomain(),
                            ex.getMessage(),
                            ex);
                    task.setTaskStatus(3);
                    task.setFinishedAt(LocalDateTime.now());
                    task.setLastError(StrUtil.maxLength(ex.getMessage(), 480));
                    contentReviewTaskMapper.updateById(task);
                }
            });
            return;
        }
        DomainWhitelistRules domainRules = parseDomainWhitelistRules(getString("content_review_domain_whitelist", ""));
        if (shouldSkipDomainScan(subdomain, domainRules)) {
            completeSkippedTask(task, subdomain);
            return;
        }
        List<String> urls = buildCandidateUrls(subdomain, task);
        CloseableHttpClient httpClient = buildHttpClient();
        Set<String> keywords = parseLineSet(getString("content_review_keywords", ""));
        Set<String> ignoredKeywords = resolveIgnoredKeywords(subdomain, domainRules);
        Set<String> effectiveKeywords = keywords.stream()
                .filter(keyword -> !ignoredKeywords.contains(defaultText(keyword).trim().toLowerCase()))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        int suspiciousThreshold = getInt("content_review_suspicious_threshold", 1);
        int violationThreshold = getInt("content_review_violation_threshold", 2);
        int maxUrlFollowCount = getInt("content_review_max_url_follow_count", 5);
        boolean followLinks = getBoolean("content_review_url_follow_enabled", false);
        int scannedPages = 0;
        long scannedBytes = 0L;
        int maxPages = Math.max(1, maxUrlFollowCount);
        Set<String> visited = new HashSet<>();
        List<String> queue = new ArrayList<>(urls);
        int finalResult = 0;
        String finalError = null;
        boolean placeholderRescan = false;
        boolean deferPlaceholderAbnormal = canScheduleRegularDelayedRescan(task);
        boolean confirmPlaceholderAbnormal = isRegularDelayedRescanConfirmation(task);
        ReviewAlert suspiciousAlert = null;
        ReviewAlert violationAlert = null;
        ProgressSnapshot progressSnapshot = new ProgressSnapshot(0L, null, 0, 0L);
        try (CloseableHttpClient ignored = httpClient) {
            while (!queue.isEmpty() && scannedPages < maxPages) {
                String url = queue.remove(0);
                String normalizedEntryUrl = normalizeComparableUrl(url);
                if (StringUtils.hasText(normalizedEntryUrl) && !visited.add(normalizedEntryUrl)) {
                    continue;
                }
                progressSnapshot = updateRunningTaskProgress(task.getId(), url, scannedPages, scannedBytes, progressSnapshot, false);
                ScanPayload payload;
                try {
                    payload = fetchUrlWithRetry(httpClient, url);
                } catch (Exception ex) {
                    finalResult = Math.max(finalResult, 3);
                    finalError = ex.getMessage();
                    saveRecord(subdomain, url, null, 3, 0, 0L, null, null, ex.getMessage(), List.of());
                    continue;
                }
                String finalUrl = StringUtils.hasText(payload.url()) ? payload.url() : url;
                String normalizedFinalUrl = normalizeComparableUrl(finalUrl);
                if (StringUtils.hasText(normalizedFinalUrl)
                        && StringUtils.hasText(normalizedEntryUrl)
                        && !Objects.equals(normalizedFinalUrl, normalizedEntryUrl)
                        && visited.contains(normalizedFinalUrl)) {
                    continue;
                }
                if (StringUtils.hasText(normalizedFinalUrl)) {
                    visited.add(normalizedFinalUrl);
                }
                scannedPages++;
                scannedBytes += payload.size();
                progressSnapshot = updateRunningTaskProgress(task.getId(), finalUrl, scannedPages, scannedBytes, progressSnapshot, false);
                boolean fetchFailure = isFetchFailurePage(payload);
                List<HitPayload> hits = fetchFailure ? List.of() : detectHits(payload.html(), payload.plainText(), effectiveKeywords);
                int hitCount = hits.stream().map(HitPayload::count).mapToInt(Integer::intValue).sum();
                int keywordResult = hitCount >= violationThreshold ? 4 : hitCount >= suspiciousThreshold ? 1 : 0;
                int result = keywordResult;
                String recordError = null;
                if (fetchFailure) {
                    result = 3;
                    recordError = "页面抓取失败：目标不可达、代理失败或无有效HTTP响应";
                } else if (isRescanPlaceholderPage(payload)) {
                    if (deferPlaceholderAbnormal && keywordResult == 0) {
                        placeholderRescan = true;
                        recordError = "页面疑似默认页、404、跳转或空内容，等待重扫";
                    } else if (keywordResult < 4 && shouldMarkPlaceholderAbnormal(confirmPlaceholderAbnormal, payload)) {
                        result = 2;
                        recordError = placeholderAbnormalMessage(confirmPlaceholderAbnormal, payload);
                    }
                } else if (payload.httpStatus() != null && payload.httpStatus() >= 400 && keywordResult < 4) {
                    result = 2;
                }
                if (result == 4) {
                    violationAlert = selectBetterAlert(violationAlert, payload.url(), hitCount);
                } else if (result == 1) {
                    suspiciousAlert = selectBetterAlert(suspiciousAlert, payload.url(), hitCount);
                }
                saveRecord(subdomain, finalUrl, payload.httpStatus(), result, hitCount, payload.size(), payload.title(), payload.plainText(), recordError, hits);
                finalResult = Math.max(finalResult, result);
                int remainingPages = maxPages - scannedPages;
                if (followLinks && remainingPages > 0 && isHtmlContentType(payload.contentType())) {
                    queue.addAll(extractSameHostLinks(finalUrl, payload.html()).stream().limit(remainingPages).toList());
                }
            }
        } catch (Exception ex) {
            throw new BusinessException(500, "页面抓取失败：" + StrUtil.maxLength(defaultText(ex.getMessage()), 200));
        }
        task.setScannedPages(scannedPages);
        task.setScannedBytes(scannedBytes);
        task.setTaskStatus(2);
        task.setFinishedAt(LocalDateTime.now());
        task.setCurrentUrl(null);
        task.setLastError(finalError);
        contentReviewTaskMapper.updateById(task);
        subdomain.setLastContentCheckResult(finalResult);
        subdomainMapper.updateById(subdomain);
        if (finalResult == 4) {
            applyViolationAction(subdomain);
            notifyViolation(subdomain, violationAlert != null ? violationAlert : suspiciousAlert);
        } else if (finalResult == 1) {
            notifyAdminsForReview(subdomain, suspiciousAlert, false);
        }
        updateRunningTaskProgress(task.getId(), null, scannedPages, scannedBytes, progressSnapshot, true);
        triggerCleanupPassRecords(subdomain.getId());
        scheduleRegularDelayedRescanIfNeeded(task, subdomain, finalResult, placeholderRescan && finalResult == 0);
    }

    private void scheduleRegularDelayedRescanIfNeeded(ContentReviewTask task, Subdomain subdomain, int finalResult, boolean placeholderRescan) {
        if (!canScheduleRegularDelayedRescan(task) || subdomain == null) {
            return;
        }
        if (!placeholderRescan && !CONTENT_REVIEW_ERROR_RESULTS.contains(finalResult)) {
            return;
        }
        List<String> prefixes = resolveTaskPrefixes(task);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime delayedScanAt = now.plusMinutes(Math.max(0, getInt("content_review_ns_operation_delay_minutes", 5)) * 2L);
        enqueueTask(subdomain.getId(), 1, true, prefixes, now, delayedScanAt, false, 1);
    }

    private void applyViolationAction(Subdomain subdomain) {
        int action = getInt("content_review_violation_action", 0);
        if (action == 0) {
            return;
        }
        boolean statusChanged = false;
        if (action == 1) {
            subdomain.setStatus(DomainStatusConstants.FROZEN);
            subdomain.setNotice("内容审查命中违规词，域名已被冻结");
            subdomainMapper.updateById(subdomain);
            dnsSyncService.suspendSubdomainResolution(subdomain.getId());
            statusChanged = true;
        }
        if (action == 2 || action == 4) {
            List<DnsRecord> records = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                    .eq(DnsRecord::getSubdomainId, subdomain.getId())
                    .eq(DnsRecord::getDeleted, 0));
            for (DnsRecord record : records) {
                record.setStatus(0);
                record.setSyncStatus(0);
                dnsRecordMapper.updateById(record);
                dnsSyncService.syncRecordStatus(record.getId());
            }
        }
        if (action == 3 || action == 4) {
            subdomain.setStatus(DomainStatusConstants.FORBIDDEN);
            subdomain.setNotice("内容审查命中违规词，域名已禁止操作");
            subdomainMapper.updateById(subdomain);
            statusChanged = true;
        }
        if (statusChanged) {
            whoisCacheService.evictAll();
        }
    }

    private void notifyViolation(Subdomain subdomain, ReviewAlert alert) {
        User user = userMapper.selectById(subdomain.getUserId());
        if (user != null) {
            String messageContent = buildViolationUserMessage(subdomain);
            boolean sendMail = StringUtils.hasText(user.getEmail())
                    && notificationPreferenceService.canSendSystemMail(user.getId(), USER_CONTENT_REVIEW_VIOLATION_MAIL_EVENT,
                    shouldSendMailEvent(USER_CONTENT_REVIEW_VIOLATION_MAIL_EVENT) && mailService.canSendMail());
            Message message = new Message();
            message.setTitle("域名内容审查违规提醒");
            message.setContent(messageContent);
            message.setType("risk");
            message.setTags("content_review,violation");
            message.setTargetType(1);
            message.setSendEmail(sendMail ? 1 : 0);
            message.setPublishTime(LocalDateTime.now());
            messageMapper.insert(message);
            UserMessage userMessage = new UserMessage();
            userMessage.setUserId(user.getId());
            userMessage.setMessageId(message.getId());
            userMessage.setIsRead(0);
            userMessageMapper.insert(userMessage);
            if (sendMail) {
                try {
                    mailService.sendMail(user.getEmail(), message.getTitle(), messageContent.replace("\n", "<br/>"), user.getUsername());
                } catch (Exception ex) {
                    log.warn("notify violation user mail failed: {}", ex.getMessage());
                }
            }
        }
        notifyAdminsForReview(subdomain, alert, true);
    }

    private void notifyAdminsForReview(Subdomain subdomain, ReviewAlert alert, boolean violation) {
        String eventKey = violation ? ADMIN_CONTENT_REVIEW_VIOLATION_MAIL_EVENT : ADMIN_CONTENT_REVIEW_SUSPICIOUS_MAIL_EVENT;
        if (!shouldSendMailEvent(eventKey)) {
            return;
        }
        User user = userMapper.selectById(subdomain.getUserId());
        String subject = violation ? "内容审查命中违规 - " + subdomain.getFullDomain() : "内容审查发现可疑内容 - " + subdomain.getFullDomain();
        String content = buildAdminReviewMailContent(subdomain, user, alert, violation);
        List<Admin> admins = adminMapper.selectList(new LambdaQueryWrapper<Admin>().eq(Admin::getStatus, 0));
        for (Admin admin : admins) {
            if (StringUtils.hasText(admin.getEmail())) {
                try {
                    mailService.sendMail(admin.getEmail(), subject, content, admin.getUsername());
                } catch (Exception ex) {
                    log.warn("notify admin mail failed: {}", ex.getMessage());
                }
            }
        }
    }

    private String buildViolationUserMessage(Subdomain subdomain) {
        int action = getInt("content_review_violation_action", 0);
        List<String> lines = new ArrayList<>();
        lines.add("您的域名 " + subdomain.getFullDomain() + " 可能存在违规使用情况，请及时检查。若有问题请提交工单。");
        if (action == 1) {
            lines.add("域名已被暂时冻结。");
            lines.add("清理违规内容后提交工单可恢复使用。");
        } else if (action == 2) {
            lines.add("已禁用可能违规的解析记录。");
        } else if (action == 3) {
            lines.add("域名暂时禁止操作。");
            lines.add("清理违规内容后提交工单可恢复使用。");
        } else if (action == 4) {
            lines.add("已禁用可能违规的解析记录。");
            lines.add("域名暂时禁止操作。");
            lines.add("清理违规内容后提交工单可恢复使用。");
        }
        return String.join("\n", lines);
    }

    private String buildAdminReviewMailContent(Subdomain subdomain, User user, ReviewAlert alert, boolean violation) {
        String account = user != null && StringUtils.hasText(user.getUsername()) ? user.getUsername() : String.valueOf(subdomain.getUserId());
        String reviewType = violation ? "违规命中" : "可疑命中";
        int hitCount = alert != null && alert.hitCount() != null ? alert.hitCount() : 0;
        String hitUrl = alert != null ? defaultText(alert.url()) : "";
        return "<div>内容审查检测到" + reviewType + "，请及时处理。</div>"
                + "<div style='margin-top:8px;'>域名：" + escapeHtml(subdomain.getFullDomain()) + "</div>"
                + "<div>域名所在账号：" + escapeHtml(account) + "</div>"
                + "<div>命中的违规词数量：" + hitCount + "</div>"
                + "<div>命中的URL：" + escapeHtml(hitUrl) + "</div>";
    }

    private boolean shouldSendMailEvent(String key) {
        if (!StringUtils.hasText(key)) {
            return false;
        }
        return splitCsv(getString("mail_push_events", "")).stream().anyMatch(key::equals);
    }

    private ReviewAlert selectBetterAlert(ReviewAlert current, String url, Integer hitCount) {
        ReviewAlert candidate = new ReviewAlert(url, hitCount == null ? 0 : hitCount);
        if (current == null) {
            return candidate;
        }
        if (candidate.hitCount() > current.hitCount()) {
            return candidate;
        }
        return current;
    }

    private String escapeHtml(String value) {
        return defaultText(value)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private void cleanupPassRecords(Long subdomainId) {
        int retention = getInt("content_review_pass_record_retention", 20);
        List<ContentScanRecord> passRecords = contentScanRecordMapper.selectList(new LambdaQueryWrapper<ContentScanRecord>()
                .eq(ContentScanRecord::getSubdomainId, subdomainId)
                .eq(ContentScanRecord::getScanResult, 0)
                .orderByDesc(ContentScanRecord::getScanTime));
        if (passRecords.size() <= retention) {
            return;
        }
        for (ContentScanRecord record : passRecords.subList(retention, passRecords.size())) {
            contentScanRecordMapper.deleteById(record.getId());
            contentScanHitMapper.delete(new LambdaQueryWrapper<ContentScanHit>().eq(ContentScanHit::getScanRecordId, record.getId()));
        }
    }

    private void triggerCleanupPassRecords(Long subdomainId) {
        if (subdomainId == null) {
            return;
        }
        contentReviewAsyncService.cleanupPassRecords(subdomainId, getInt("content_review_pass_record_retention", 20));
    }

    private void completeSkippedTask(ContentReviewTask task, Subdomain subdomain) {
        if (task == null || subdomain == null) {
            return;
        }
        task.setScannedPages(0);
        task.setScannedBytes(0L);
        task.setTaskStatus(2);
        task.setFinishedAt(LocalDateTime.now());
        task.setCurrentUrl(null);
        task.setLastError("域名命中扫描白名单，已跳过");
        contentReviewTaskMapper.updateById(task);
        subdomain.setLastContentCheckResult(0);
        subdomainMapper.updateById(subdomain);
        saveRecord(subdomain, null, null, 0, 0, 0L, null, null, "域名命中扫描白名单，已跳过", List.of());
        triggerCleanupPassRecords(subdomain.getId());
    }

    private void saveRecord(Subdomain subdomain, String url, Integer httpStatus, Integer result, Integer hitCount, Long size,
                            String title, String text, String error, List<HitPayload> hits) {
        ContentScanRecord record = new ContentScanRecord();
        record.setSubdomainId(subdomain.getId());
        record.setUserId(subdomain.getUserId());
        record.setFullDomain(subdomain.getFullDomain());
        record.setScanUrl(url);
        record.setHttpStatus(httpStatus);
        record.setScanResult(result);
        record.setKeywordHitCount(hitCount);
        record.setPageCount(1);
        record.setTrafficBytes(size);
        record.setPageTitle(StrUtil.maxLength(title, 255));
        record.setPlainTextContent(StrUtil.maxLength(text, 12000));
        record.setErrorMessage(StrUtil.maxLength(error, 500));
        record.setHandled(0);
        record.setScanTime(LocalDateTime.now());
        contentScanRecordMapper.insert(record);
        for (HitPayload hit : hits.stream().limit(20).toList()) {
            ContentScanHit item = new ContentScanHit();
            item.setScanRecordId(record.getId());
            item.setKeyword(hit.keyword());
            item.setSnippetContent(StrUtil.maxLength(hit.snippet(), 1200));
            item.setExtendedContent(StrUtil.maxLength(hit.extended(), 6000));
            item.setHitCount(hit.count());
            contentScanHitMapper.insert(item);
        }
    }

    private ScanPayload fetchUrlWithRetry(CloseableHttpClient httpClient, String url) {
        ScanPayload first = fetchUrl(httpClient, url);
        if (!shouldRetryFetch(first)) {
            return first;
        }
        try {
            Thread.sleep(1200L);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        ScanPayload second = fetchUrl(httpClient, url);
        if (!shouldRetryFetch(second)) {
            return second;
        }
        ScanPayload fallback = fetchAlternateScheme(httpClient, url);
        if (fallback != null && !shouldRetryFetch(fallback)) {
            return fallback;
        }
        return fallback != null ? fallback : second;
    }

    private ScanPayload fetchUrl(CloseableHttpClient httpClient, String url) {
        boolean followRedirect = getBoolean("content_review_redirect_follow_enabled", true);
        int redirectMaxCount = Math.max(0, getInt("content_review_redirect_max_count", 3));
        String currentUrl = url;
        int redirectCount = 0;
        while (true) {
            String requestUrl = currentUrl;
            int currentRedirectCount = redirectCount;
            HttpGet request = new HttpGet(requestUrl);
            request.setHeader(HttpHeaders.USER_AGENT, "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/123.0 Safari/537.36");
            request.setHeader(HttpHeaders.ACCEPT, "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
            HttpClientResponseHandler<FetchStep> responseHandler = response -> {
                if (followRedirect && isRedirectStatus(response.getCode())) {
                    Header locationHeader = response.getFirstHeader(HttpHeaders.LOCATION);
                    String location = locationHeader == null ? null : locationHeader.getValue();
                    if (StringUtils.hasText(location)) {
                        if (currentRedirectCount >= redirectMaxCount) {
                            throw new BusinessException(500, "页面重定向次数超过限制");
                        }
                        String nextUrl = URI.create(requestUrl).resolve(location).toString();
                        EntityUtils.consumeQuietly(response.getEntity());
                        return new FetchStep(null, nextUrl, currentRedirectCount + 1);
                    }
                }
                byte[] body = response.getEntity() == null ? new byte[0] : EntityUtils.toByteArray(response.getEntity());
                Header contentTypeHeader = response.getFirstHeader(HttpHeaders.CONTENT_TYPE);
                String contentType = contentTypeHeader == null ? "" : defaultText(contentTypeHeader.getValue());
                String html = "";
                String plainText = "";
                String title = null;
                try {
                    String path = URI.create(requestUrl).getPath();
                    if ((isHtmlContentType(contentType) || contentType.isEmpty()) && !isStaticResourcePath(path)) {
                        html = new String(body, StandardCharsets.UTF_8);
                        plainText = extractPlainText(html);
                        Matcher titleMatcher = TITLE_PATTERN.matcher(html);
                        title = titleMatcher.find() ? titleMatcher.group(1).trim() : null;
                    }
                } catch (Exception ignored) {
                }
                return new FetchStep(new ScanPayload(requestUrl, response.getCode(), title, html, plainText, (long) body.length, contentType), null, currentRedirectCount);
            };
            try {
                FetchStep step = httpClient.execute(request, responseHandler);
                if (step.payload() != null) {
                    return step.payload();
                }
                currentUrl = step.nextUrl();
                redirectCount = step.redirectCount();
            } catch (BusinessException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new BusinessException(500, "页面抓取失败：" + StrUtil.maxLength(defaultText(ex.getMessage()), 200));
            }
        }
    }

    private boolean shouldRetryFetch(ScanPayload payload) {
        if (payload == null) {
            return true;
        }
        if (payload.httpStatus() == null || payload.httpStatus() >= 400) {
            return false;
        }
        String text = (defaultText(payload.title()) + " " + defaultText(payload.plainText())).toLowerCase();
        return containsChallengeText(text);
    }

    private boolean containsChallengeText(String text) {
        return text.contains("captcha")
                || text.contains("turnstile")
                || text.contains("cloudflare")
                || text.contains("security check")
                || text.contains("verify you are human")
                || text.contains("robot check")
                || text.contains("just a moment")
                || text.contains("checking your browser")
                || text.contains("cf-browser-verification")
                || text.contains("enable javascript and cookies")
                || text.contains("访问受限")
                || text.contains("安全验证")
                || text.contains("人机验证")
                || text.contains("请完成验证")
                || text.contains("访问验证");
    }

    private List<HitPayload> detectHits(String html, String plainText, Set<String> keywords) {
        if (!StringUtils.hasText(plainText) || keywords.isEmpty()) {
            return List.of();
        }
        List<HitPayload> result = new ArrayList<>();
        String source = plainText.toLowerCase();
        String rawHtml = defaultText(html);
        String rawHtmlLower = rawHtml.toLowerCase();
        for (String keyword : keywords) {
            String lower = keyword.toLowerCase();
            int index = source.indexOf(lower);
            int count = 0;
            while (index >= 0) {
                count++;
                index = source.indexOf(lower, index + lower.length());
            }
            if (count > 0) {
                String snippet = extractHitContext(rawHtml, rawHtmlLower, lower, 120, 360);
                String extended = extractHitContext(rawHtml, rawHtmlLower, lower, 300, 1200);
                if (!StringUtils.hasText(snippet)) {
                    int first = source.indexOf(lower);
                    int start = Math.max(0, first - 80);
                    int end = Math.min(plainText.length(), first + lower.length() + 160);
                    snippet = plainText.substring(start, end);
                }
                if (!StringUtils.hasText(extended)) {
                    int first = source.indexOf(lower);
                    int start = Math.max(0, first - 200);
                    int end = Math.min(plainText.length(), first + lower.length() + 600);
                    extended = plainText.substring(start, end);
                }
                result.add(new HitPayload(keyword, snippet, extended, count));
            }
        }
        return result;
    }

    private String extractPlainText(String html) {
        String sanitized = COMMENT_PATTERN.matcher(defaultText(html)).replaceAll(" ");
        sanitized = SCRIPT_PATTERN.matcher(sanitized).replaceAll(" ");
        sanitized = STYLE_PATTERN.matcher(sanitized).replaceAll(" ");
        sanitized = NOSCRIPT_PATTERN.matcher(sanitized).replaceAll(" ");
        sanitized = SVG_PATTERN.matcher(sanitized).replaceAll(" ");
        sanitized = TAG_PATTERN.matcher(sanitized).replaceAll(" ");
        return normalizeContentText(sanitized);
    }

    private String normalizeContentText(String text) {
        return defaultText(text)
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace('\u00A0', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String extractHitContext(String source, String lowerSource, String keyword, int before, int after) {
        if (!StringUtils.hasText(source) || !StringUtils.hasText(keyword)) {
            return null;
        }
        int index = lowerSource.indexOf(keyword);
        if (index < 0) {
            return null;
        }
        int start = Math.max(0, index - before);
        int end = Math.min(source.length(), index + keyword.length() + after);
        return normalizeContentText(source.substring(start, end));
    }

    private List<String> extractSameHostLinks(String baseUrl, String html) {
        if (!StringUtils.hasText(html)) {
            return List.of();
        }
        URI base = URI.create(baseUrl);
        List<String> links = new ArrayList<>();
        Matcher matcher = LINK_PATTERN.matcher(html);
        while (matcher.find()) {
            String link = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
            if (!StringUtils.hasText(link) || !isFollowableLink(link)) {
                continue;
            }
            URI resolved = base.resolve(link);
            if (Objects.equals(base.getHost(), resolved.getHost())) {
                String normalized = normalizeFollowUrl(resolved);
                if (StringUtils.hasText(normalized) && !isStaticResourcePath(resolved.getPath())) {
                    links.add(normalized);
                }
            }
        }
        return links.stream().distinct().limit(10).toList();
    }

    private List<String> buildCandidateUrls(Subdomain subdomain, ContentReviewTask task) {
        List<String> paths = splitCsv(getString("content_review_auto_paths", "/,/index"));
        return buildBaseUrls(subdomain, resolveTaskPrefixes(task)).stream()
                .flatMap(base -> paths.stream().map(path -> path.startsWith("/") ? base + path : base + "/" + path))
                .distinct()
                .toList();
    }

    private List<QueuedScanTarget> chooseRoundRobinCandidatesDb(int limit) {
        long cursor = getRuntimeLong("content_review_round_robin_cursor", 0L);
        List<DnsRecord> collected = new ArrayList<>();
        int attempt = 0;
        long currentCursor = cursor;
        while (collected.size() < limit * 5 && attempt < 5) {
            List<DnsRecord> batch = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                    .gt(DnsRecord::getId, currentCursor)
                    .eq(DnsRecord::getDeleted, 0)
                    .orderByAsc(DnsRecord::getId)
                    .last("limit " + (limit * 10)));
            if (batch.isEmpty()) {
                if (currentCursor == 0) break;
                currentCursor = 0;
                attempt++;
                continue;
            }
            collected.addAll(batch);
            currentCursor = batch.get(batch.size() - 1).getId();
        }
        return filterAndGroupCandidates(collected, limit);
    }

    private List<QueuedScanTarget> chooseRandomCandidatesDb(int limit) {
        DnsRecord maxRecord = dnsRecordMapper.selectOne(new LambdaQueryWrapper<DnsRecord>()
                .orderByDesc(DnsRecord::getId).last("limit 1"));
        if (maxRecord == null) return List.of();
        long maxId = maxRecord.getId();
        
        List<DnsRecord> collected = new ArrayList<>();
        int attempt = 0;
        while (collected.size() < limit * 5 && attempt < 10) {
            long randomId = ThreadLocalRandom.current().nextLong(maxId + 1);
            List<DnsRecord> batch = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                    .ge(DnsRecord::getId, randomId)
                    .eq(DnsRecord::getDeleted, 0)
                    .orderByAsc(DnsRecord::getId)
                    .last("limit 20"));
            if (!batch.isEmpty()) {
                collected.addAll(batch);
            }
            attempt++;
        }
        if (collected.isEmpty()) return List.of();
        Collections.shuffle(collected, ThreadLocalRandom.current());
        return filterAndGroupCandidates(collected, limit);
    }

    private List<QueuedScanTarget> filterAndGroupCandidates(List<DnsRecord> records, int limit) {
        if (records == null || records.isEmpty() || limit <= 0) return List.of();
        
        Set<Long> subdomainIds = records.stream()
                .map(DnsRecord::getSubdomainId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (subdomainIds.isEmpty()) return List.of();
        
        Set<Long> validSubdomainIds = subdomainMapper.selectList(new LambdaQueryWrapper<Subdomain>()
                .in(Subdomain::getId, subdomainIds)
                .eq(Subdomain::getStatus, DomainStatusConstants.NORMAL))
                .stream().map(Subdomain::getId).collect(Collectors.toSet());
                
        Set<Long> busySubdomainIds = contentReviewTaskMapper.selectList(new LambdaQueryWrapper<ContentReviewTask>()
                .in(ContentReviewTask::getSubdomainId, validSubdomainIds)
                .in(ContentReviewTask::getTaskStatus, List.of(0, 1)))
                .stream().map(ContentReviewTask::getSubdomainId).collect(Collectors.toSet());
                
        Set<Long> nsSubdomainIds = records.stream()
                .filter(record -> record != null && "NS".equalsIgnoreCase(record.getRecordType()))
                .map(DnsRecord::getSubdomainId)
                .collect(Collectors.toSet());

        Map<Long, QueuedScanTarget> selectedBySubdomain = new LinkedHashMap<>();
        for (DnsRecord record : records) {
            if (record == null || record.getId() == null || record.getSubdomainId() == null) continue;
            if (!validSubdomainIds.contains(record.getSubdomainId())) continue;
            if (busySubdomainIds.contains(record.getSubdomainId())) continue;
            
            boolean nsTask = nsSubdomainIds.contains(record.getSubdomainId());
            List<String> prefixes = nsTask ? List.of() : resolveTargetPrefixesForRecord(record);
            if (!nsTask && prefixes.isEmpty()) continue;
            
            QueuedScanTarget existing = selectedBySubdomain.get(record.getSubdomainId());
            if (existing == null) {
                selectedBySubdomain.put(record.getSubdomainId(), new QueuedScanTarget(record.getId(), record.getSubdomainId(), prefixes, nsTask));
            } else {
                selectedBySubdomain.put(record.getSubdomainId(), new QueuedScanTarget(
                        record.getId(),
                        record.getSubdomainId(),
                        nsTask || existing.nsTask() ? List.of() : mergePrefixes(existing.targetPrefixes(), prefixes),
                        nsTask || existing.nsTask()
                ));
            }
            if (selectedBySubdomain.size() >= limit) break;
        }
        return new ArrayList<>(selectedBySubdomain.values());
    }

    private String buildBaseUrl(Subdomain subdomain) {
        return buildBaseUrl(subdomain, resolveDefaultTargetPrefixes(subdomain));
    }

    private String buildBaseUrl(Subdomain subdomain, List<String> prefixes) {
        return buildBaseUrls(subdomain, prefixes).stream().findFirst().orElse("https://" + subdomain.getFullDomain());
    }

    private List<String> buildBaseUrls(Subdomain subdomain, List<String> prefixes) {
        return resolveTargetDomains(subdomain, prefixes).stream()
                .flatMap(domain -> List.of("https://" + domain, "http://" + domain).stream())
                .distinct()
                .toList();
    }

    private String normalizeComparableUrl(String url) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        try {
            URI uri = URI.create(url.trim());
            String scheme = defaultText(uri.getScheme()).toLowerCase();
            String host = defaultText(uri.getHost()).toLowerCase();
            if (!StringUtils.hasText(scheme) || !StringUtils.hasText(host)) {
                return normalizeFollowUrl(uri);
            }
            int port = uri.getPort();
            int normalizedPort = port;
            if (("http".equals(scheme) && port == 80) || ("https".equals(scheme) && port == 443)) {
                normalizedPort = -1;
            }
            String path = StringUtils.hasText(uri.getPath()) ? uri.getPath() : "/";
            URI normalized = new URI(scheme, uri.getUserInfo(), host, normalizedPort, path, uri.getQuery(), null);
            return normalized.toString();
        } catch (Exception ex) {
            return defaultText(url).trim();
        }
    }

    private LocalDateTime resolveNextScanAt(Integer source) {
        return resolveNextScanAt(source, LocalDateTime.now(), false);
    }

    private LocalDateTime resolveNextScanAt(Integer source, LocalDateTime queuedAt, boolean containsNsRecord) {
        LocalDateTime baseTime = queuedAt == null ? LocalDateTime.now() : queuedAt;
        if (containsNsRecord) {
            return baseTime.plusMinutes(Math.max(0, getInt("content_review_ns_operation_delay_minutes", 5)));
        }
        if (!Objects.equals(source, 1)) {
            return baseTime;
        }
        return baseTime.plusSeconds(Math.max(0, getInt("content_review_operation_delay_seconds", 10)));
    }

    private boolean containsNsRecord(List<DnsRecord> records) {
        return records != null && records.stream().anyMatch(record -> record != null && ("NS".equalsIgnoreCase(record.getRecordType()) || (record.getHostRecord() != null && record.getHostRecord().contains("*"))));
    }

    private ProgressSnapshot updateRunningTaskProgress(Long taskId,
                                                       String currentUrl,
                                                       int scannedPages,
                                                       long scannedBytes,
                                                       ProgressSnapshot previous,
                                                       boolean force) {
        long nowMillis = System.currentTimeMillis();
        if (!force && previous != null) {
            boolean sameProgress = Objects.equals(previous.currentUrl(), currentUrl)
                    && Objects.equals(previous.scannedPages(), scannedPages)
                    && Objects.equals(previous.scannedBytes(), scannedBytes);
            if (sameProgress) {
                return previous;
            }
            if (nowMillis - previous.flushAtMillis() < TASK_PROGRESS_FLUSH_INTERVAL_MILLIS) {
                return new ProgressSnapshot(previous.flushAtMillis(), currentUrl, scannedPages, scannedBytes);
            }
        }
        ContentReviewTask updating = new ContentReviewTask();
        updating.setCurrentUrl(currentUrl);
        updating.setScannedPages(scannedPages);
        updating.setScannedBytes(scannedBytes);
        contentReviewTaskMapper.update(updating, new LambdaUpdateWrapper<ContentReviewTask>()
                .eq(ContentReviewTask::getId, taskId)
                .eq(ContentReviewTask::getTaskStatus, 1));
        return new ProgressSnapshot(nowMillis, currentUrl, scannedPages, scannedBytes);
    }

    private ClaimedTask tryClaimTask(ContentReviewTask task) {
        if (task == null || task.getId() == null) {
            return null;
        }
        Subdomain subdomain = subdomainMapper.selectById(task.getSubdomainId());
        if (subdomain == null) {
            contentReviewTaskMapper.deleteById(task.getId());
            return null;
        }
        LocalDateTime startedAt = LocalDateTime.now();
        String currentUrl = isNsTask(task) ? buildBaseUrl(subdomain, List.of("@")) : buildBaseUrl(subdomain, resolveTaskPrefixes(task));
        ContentReviewTask updating = new ContentReviewTask();
        updating.setTaskStatus(1);
        updating.setStartedAt(startedAt);
        updating.setCurrentUrl(currentUrl);
        updating.setScannedPages(task.getScannedPages() == null ? 0 : task.getScannedPages());
        updating.setScannedBytes(task.getScannedBytes() == null ? 0L : task.getScannedBytes());
        int updated = contentReviewTaskMapper.update(updating, new LambdaUpdateWrapper<ContentReviewTask>()
                .eq(ContentReviewTask::getId, task.getId())
                .eq(ContentReviewTask::getTaskStatus, 0));
        if (updated == 0) {
            return null;
        }
        task.setTaskStatus(1);
        task.setStartedAt(startedAt);
        task.setCurrentUrl(currentUrl);
        return new ClaimedTask(task, subdomain);
    }

    private CloseableHttpClient buildHttpClient() {
        return buildHttpClient(true);
    }

    private CloseableHttpClient buildHttpClient(ProxyConfig proxyConfig) {
        int timeoutSeconds = Math.max(1, getInt("content_review_timeout_seconds", 15));
        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectionRequestTimeout(Timeout.ofSeconds(timeoutSeconds))
                .setResponseTimeout(Timeout.ofSeconds(timeoutSeconds))
                .setRedirectsEnabled(false)
                .build();
        var builder = HttpClients.custom()
                .setDefaultRequestConfig(requestConfig)
                .disableRedirectHandling();
        if (proxyConfig != null) {
            HttpHost proxy = new HttpHost("http", proxyConfig.host(), proxyConfig.port());
            builder.setRoutePlanner(new DefaultProxyRoutePlanner(proxy));
            if (StringUtils.hasText(proxyConfig.username())) {
                BasicCredentialsProvider credentialsProvider = new BasicCredentialsProvider();
                credentialsProvider.setCredentials(
                        new AuthScope(proxy),
                        new UsernamePasswordCredentials(proxyConfig.username(), defaultText(proxyConfig.password()).toCharArray())
                );
                builder.setDefaultCredentialsProvider(credentialsProvider);
            }
        }
        return builder.build();
    }

    private CloseableHttpClient buildHttpClient(boolean useProxy) {
        int timeoutSeconds = Math.max(1, getInt("content_review_timeout_seconds", 15));
        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectionRequestTimeout(Timeout.ofSeconds(timeoutSeconds))
                .setResponseTimeout(Timeout.ofSeconds(timeoutSeconds))
                .setRedirectsEnabled(false)
                .build();
        var builder = HttpClients.custom()
                .setDefaultRequestConfig(requestConfig)
                .disableRedirectHandling();
        ProxyConfig proxyConfig = useProxy ? resolveProxyConfig() : null;
        if (proxyConfig != null) {
            HttpHost proxy = new HttpHost("http", proxyConfig.host(), proxyConfig.port());
            builder.setRoutePlanner(new DefaultProxyRoutePlanner(proxy));
            if (StringUtils.hasText(proxyConfig.username())) {
                BasicCredentialsProvider credentialsProvider = new BasicCredentialsProvider();
                credentialsProvider.setCredentials(
                        new AuthScope(proxy),
                        new UsernamePasswordCredentials(proxyConfig.username(), defaultText(proxyConfig.password()).toCharArray())
                );
                builder.setDefaultCredentialsProvider(credentialsProvider);
            }
        }
        return builder.build();
    }

    private ProxyConfig resolveProxyConfig() {
        if (!getBoolean("content_review_proxy_enabled", false)) {
            return null;
        }
        String provider = getString("content_review_proxy_provider", "").trim();
        if (StringUtils.hasText(provider) && !"brightdata".equalsIgnoreCase(provider)) {
            return null;
        }
        String host = getString("content_review_proxy_host", "").trim();
        int port = getInt("content_review_proxy_port", 0);
        if (!StringUtils.hasText(host) || port <= 0) {
            return null;
        }
        return new ProxyConfig(host, port, getString("content_review_proxy_username", "").trim(), getString("content_review_proxy_password", ""));
    }

    private ProxyConfig resolveProxyConfig(ContentReviewSettingsUpdateRequest request) {
        if (request == null || nullSafe(request.getProxyEnabled(), 0) != 1) {
            return null;
        }
        String provider = defaultText(request.getProxyProvider()).trim();
        if (StringUtils.hasText(provider) && !"brightdata".equalsIgnoreCase(provider)) {
            return null;
        }
        String host = defaultText(request.getProxyHost()).trim();
        int port = nullSafe(request.getProxyPort(), 0);
        if (!StringUtils.hasText(host) || port <= 0) {
            return null;
        }
        return new ProxyConfig(host, port, defaultText(request.getProxyUsername()).trim(), defaultText(request.getProxyPassword()));
    }

    private boolean shouldUseCrtProxy(ContentReviewSettingsUpdateRequest request) {
        if (request == null) {
            return getBoolean("content_review_ns_crt_proxy_enabled", false);
        }
        if (!shouldEnableHttpModeProxy(nullSafe(request.getNsCrtRequestMode(), 1))) {
            return false;
        }
        return nullSafe(request.getNsCrtProxyEnabled(), 0) == 1;
    }

    private boolean shouldEnableHttpModeProxy(int requestMode) {
        return requestMode != 2;
    }

    private List<String> resolveTargetPrefixesForDnsChange(List<DnsRecord> changedRecords) {
        List<String> result = new ArrayList<>();
        for (DnsRecord record : changedRecords) {
            result.addAll(resolveTargetPrefixesForRecord(record));
        }
        return normalizePrefixes(result);
    }

    private List<String> resolveTargetPrefixesForRecord(DnsRecord record) {
        if (record == null) {
            return List.of();
        }
        String recordType = defaultText(record.getRecordType()).trim().toUpperCase();
        String hostRecord = normalizeHostRecord(record.getHostRecord());
        if (hostRecord.contains("*")) {
            return List.of();
        }
        if ("NS".equals(recordType)) {
            return resolveConfiguredScanPrefixes().stream()
                    .map(prefix -> combineHostRecordPrefix(hostRecord, prefix))
                    .distinct()
                    .toList();
        }
        return normalizePrefixes(List.of(hostRecord));
    }

    private List<String> resolveConfiguredScanPrefixes() {
        List<String> prefixes = normalizePrefixes(splitCsv(getString("content_review_subdomain_prefixes", "@\nwww")));
        return prefixes.isEmpty() ? List.of("@") : prefixes;
    }

    private String normalizeHostRecord(String hostRecord) {
        String value = defaultText(hostRecord).trim().toLowerCase();
        return StringUtils.hasText(value) ? value : "@";
    }

    private String combineHostRecordPrefix(String baseHostRecord, String scanPrefix) {
        String base = normalizeHostRecord(baseHostRecord);
        String prefix = normalizeHostRecord(scanPrefix);
        if ("@".equals(prefix)) {
            return base;
        }
        if ("@".equals(base)) {
            return prefix;
        }
        return prefix + "." + base;
    }

    private List<String> resolveTaskPrefixes(ContentReviewTask task) {
        if (isNsTask(task)) {
            return List.of("@");
        }
        List<String> prefixes = normalizePrefixes(splitCsv(task == null ? "" : task.getTargetPrefixes()));
        if (!prefixes.isEmpty()) {
            return prefixes;
        }
        if (task == null || task.getSubdomainId() == null) {
            return List.of("@");
        }
        Subdomain subdomain = subdomainMapper.selectById(task.getSubdomainId());
        return resolveDefaultTargetPrefixes(subdomain);
    }

    private List<String> resolveDefaultTargetPrefixes(Subdomain subdomain) {
        if (subdomain == null || subdomain.getId() == null) {
            return List.of("@");
        }
        List<DnsRecord> records = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, subdomain.getId())
                .eq(DnsRecord::getDeleted, 0)
                .orderByAsc(DnsRecord::getId));
        List<String> prefixes = new ArrayList<>();
        for (DnsRecord record : records) {
            prefixes.addAll(resolveTargetPrefixesForRecord(record));
        }
        List<String> normalized = normalizePrefixes(prefixes);
        return normalized.isEmpty() ? List.of("@") : normalized;
    }

    private List<String> resolveTargetDomains(Subdomain subdomain, List<String> prefixes) {
        return normalizePrefixes(prefixes).stream()
                .map(prefix -> buildFullDomainForPrefix(subdomain, prefix))
                .distinct()
                .toList();
    }

    private String buildFullDomainForPrefix(Subdomain subdomain, String prefix) {
        String normalized = normalizeHostRecord(prefix);
        if ("@".equals(normalized)) {
            return subdomain.getFullDomain();
        }
        return normalized + "." + subdomain.getFullDomain();
    }

    private List<String> mergePrefixes(List<String> existingPrefixes, List<String> incomingPrefixes) {
        List<String> merged = new ArrayList<>(normalizePrefixes(existingPrefixes));
        for (String prefix : normalizePrefixes(incomingPrefixes)) {
            if (!merged.contains(prefix)) {
                merged.add(prefix);
            }
        }
        return merged;
    }

    private List<String> normalizePrefixes(List<String> prefixes) {
        if (prefixes == null) {
            return List.of();
        }
        return prefixes.stream()
                .map(this::normalizeHostRecord)
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
    }

    private boolean isRedirectStatus(int statusCode) {
        return statusCode == 301 || statusCode == 302 || statusCode == 303 || statusCode == 307 || statusCode == 308;
    }

    private ScanPayload fetchAlternateScheme(CloseableHttpClient httpClient, String url) {
        try {
            URI uri = URI.create(url);
            String scheme = defaultText(uri.getScheme()).toLowerCase();
            if (!"http".equals(scheme) && !"https".equals(scheme)) {
                return null;
            }
            String alternateScheme = "https".equals(scheme) ? "http" : "https";
            URI alternateUri = new URI(alternateScheme, uri.getUserInfo(), uri.getHost(), uri.getPort(), uri.getPath(), uri.getQuery(), uri.getFragment());
            return fetchUrl(httpClient, alternateUri.toString());
        } catch (Exception ex) {
            return null;
        }
    }

    private boolean shouldCreateNsTask(Long subdomainId, List<DnsRecord> changedRecords) {
        if (subdomainId == null) {
            return false;
        }
        if (containsNsRecord(changedRecords)) {
            return true;
        }
        return hasNsRecord(subdomainId);
    }

    private boolean hasNsRecord(Long subdomainId) {
        if (subdomainId == null) {
            return false;
        }
        return dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, subdomainId)
                .eq(DnsRecord::getDeleted, 0)
                .and(w -> w.eq(DnsRecord::getRecordType, "NS").or().like(DnsRecord::getHostRecord, "*"))) > 0;
    }

    private void expandNsTask(ContentReviewTask task, Subdomain subdomain) {
        List<String> targetPrefixes = resolveNsTaskTargetPrefixes(subdomain);
        task.setTaskStatus(2);
        task.setFinishedAt(LocalDateTime.now());
        task.setCurrentUrl(null);
        task.setLastError(null);
        contentReviewTaskMapper.updateById(task);
        if (!targetPrefixes.isEmpty()) {
            enqueueTaskBatches(subdomain.getId(), task.getTaskSource(), targetPrefixes, true, LocalDateTime.now(), LocalDateTime.now());
        }
    }

    private List<String> resolveNsTaskTargetPrefixes(Subdomain subdomain) {
        if (subdomain == null || !StringUtils.hasText(subdomain.getFullDomain())) {
            return List.of();
        }
        int nsScanMode = getInt("content_review_ns_scan_mode", 1);
        LinkedHashSet<String> prefixes = new LinkedHashSet<>();
        if (nsScanMode == 1 || nsScanMode == 3) {
            prefixes.addAll(resolveConfiguredScanPrefixes());
        }
        if (nsScanMode == 2 || nsScanMode == 3) {
            try {
                prefixes.addAll(resolveCrtShTargetPrefixes(subdomain));
            } catch (Exception ex) {
                if (nsScanMode == 2) {
                    throw ex;
                }
                log.warn("resolve crt.sh target prefixes failed for {}: {}", subdomain.getFullDomain(), ex.getMessage());
            }
        }
        return normalizePrefixes(new ArrayList<>(prefixes));
    }

    private List<String> resolveCrtShTargetPrefixes(Subdomain subdomain) {
        List<CrtDomainCandidate> domains = fetchCrtShDomains(subdomain);
        if (domains.isEmpty()) {
            return List.of();
        }
        return domains.stream()
                .map(item -> toPrefix(subdomain, item.domain()))
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
    }

    private List<CrtDomainCandidate> fetchCrtShDomains(Subdomain subdomain) {
        String fullDomain = subdomain == null ? "" : defaultText(subdomain.getFullDomain()).trim().toLowerCase();
        if (!StringUtils.hasText(fullDomain)) {
            return List.of();
        }
        int requestMode = getInt("content_review_ns_crt_request_mode", 1);
        return fetchCrtShDomainsByMode(fullDomain, requestMode,
                Math.max(0, getInt("content_review_ns_crt_retry_count", 0)),
                Math.max(1, getInt("content_review_ns_crt_max_domain_count", 20)),
                null).domains();
    }

    private CrtFetchResult fetchCrtShDomainsByMode(String fullDomain,
                                                   int requestMode,
                                                   int retryCount,
                                                   int maxDomainCount,
                                                   ContentReviewSettingsUpdateRequest request) {
        if (requestMode == 2) {
            return new CrtFetchResult(2, fetchCrtShDomainsViaPostgres(fullDomain, retryCount, maxDomainCount));
        }
        if (requestMode == 3) {
            try {
                List<CrtDomainCandidate> postgresDomains = fetchCrtShDomainsViaPostgres(fullDomain, retryCount, maxDomainCount);
                log.info("crt.sh综合模式优先使用PostgreSQL成功，domain={}, count={}", fullDomain, postgresDomains.size());
                return new CrtFetchResult(2, postgresDomains);
            } catch (Exception ex) {
                log.warn("crt.sh综合模式PostgreSQL失败，回退Web API，domain={}, message={}", fullDomain, defaultText(ex.getMessage()), ex);
                return new CrtFetchResult(1, fetchCrtShDomainsViaHttp(fullDomain, shouldUseCrtProxy(request), retryCount, maxDomainCount, request));
            }
        }
        return new CrtFetchResult(1, fetchCrtShDomainsViaHttp(fullDomain, shouldUseCrtProxy(request), retryCount, maxDomainCount, request));
    }

    private List<CrtDomainCandidate> fetchCrtShDomainsViaHttp(String fullDomain) {
        return fetchCrtShDomainsViaHttp(fullDomain,
                getBoolean("content_review_ns_crt_proxy_enabled", false),
                Math.max(0, getInt("content_review_ns_crt_retry_count", 0)),
                Math.max(1, getInt("content_review_ns_crt_max_domain_count", 20)),
                null);
    }

    private List<CrtDomainCandidate> fetchCrtShDomainsViaHttp(String fullDomain,
                                                               boolean useProxy,
                                                               int retryCount,
                                                               int maxDomainCount,
                                                               ContentReviewSettingsUpdateRequest request) {
        ProxyConfig proxyConfig = useProxy ? (request == null ? resolveProxyConfig() : resolveProxyConfig(request)) : null;
        if (useProxy && proxyConfig == null) {
            throw new BusinessException(400, "已启用crt.sh代理请求，但抓取代理未配置");
        }
        String queryUrl = "https://crt.sh/json?q=" + URLEncoder.encode(fullDomain, StandardCharsets.UTF_8);
        Exception lastException = null;
        for (int attempt = 0; attempt <= retryCount; attempt++) {
            try (CloseableHttpClient httpClient = useProxy ? buildHttpClient(proxyConfig) : buildHttpClient(false)) {
                HttpGet httpRequest = new HttpGet(queryUrl);
                httpRequest.setHeader(HttpHeaders.USER_AGENT, "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/123.0 Safari/537.36");
                httpRequest.setHeader(HttpHeaders.ACCEPT, "application/json,text/plain;q=0.9,*/*;q=0.8");
                String body = httpClient.execute(httpRequest, response -> {
                    if (response.getCode() >= 400) {
                        throw new BusinessException(500, "crt.sh请求失败，状态码：" + response.getCode());
                    }
                    byte[] raw = response.getEntity() == null ? new byte[0] : EntityUtils.toByteArray(response.getEntity());
                    return new String(raw, StandardCharsets.UTF_8);
                });
                return parseCrtShDomains(body, fullDomain, maxDomainCount);
            } catch (Exception ex) {
                lastException = ex;
                if (attempt >= retryCount) {
                    break;
                }
                try {
                    Thread.sleep(10000L);
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                    throw new BusinessException(500, "crt.sh请求被中断");
                }
            }
        }
        throw new BusinessException(500, "crt.sh请求失败：" + StrUtil.maxLength(defaultText(lastException == null ? null : lastException.getMessage()), 200));
    }

    private List<CrtDomainCandidate> fetchCrtShDomainsViaPostgres(String fullDomain) {
        return fetchCrtShDomainsViaPostgres(fullDomain,
                Math.max(0, getInt("content_review_ns_crt_retry_count", 0)),
                Math.max(1, getInt("content_review_ns_crt_max_domain_count", 20)));
    }

    private List<CrtDomainCandidate> fetchCrtShDomainsViaPostgres(String fullDomain, int retryCount, int maxDomainCount) {
        Exception lastException = null;
        for (int attempt = 0; attempt <= retryCount; attempt++) {
            try {
                log.info("开始执行crt.sh PostgreSQL查询，domain={}, attempt={}, maxDomainCount={}", fullDomain, attempt + 1, maxDomainCount);
                return queryCrtShDomainsViaPostgres(fullDomain, maxDomainCount);
            } catch (Exception ex) {
                lastException = ex;
                log.warn("crt.sh PostgreSQL查询失败，domain={}, attempt={}, message={}", fullDomain, attempt + 1, defaultText(ex.getMessage()), ex);
                if (attempt >= retryCount) {
                    break;
                }
                try {
                    Thread.sleep(10000L);
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                    throw new BusinessException(500, "crt.sh数据库请求被中断");
                }
            }
        }
        throw new BusinessException(500, "crt.sh数据库查询失败：" + StrUtil.maxLength(defaultText(lastException == null ? null : lastException.getMessage()), 200));
    }

    private record CrtFetchResult(int resolvedMode, List<CrtDomainCandidate> domains) {
    }

    private List<CrtDomainCandidate> queryCrtShDomainsViaPostgres(String fullDomain, int maxDomainCount) {
        String baseDomain = fullDomain.trim().toLowerCase();
        if (!StringUtils.hasText(baseDomain)) {
            return List.of();
        }
        String jdbcUrl = "jdbc:postgresql://crt.sh:5432/certwatch?sslmode=require&loginTimeout=10&socketTimeout=20&tcpKeepAlive=true";
        int candidateLimit = Math.min(Math.max(maxDomainCount * 20, 200), 2000);
        String sql = "with ci as ( "
                + "select sub.certificate_id as id, sub.issuer_ca_id as issuer_ca_id, array_agg(sub.name_value) as name_values, x509_commonName(sub.certificate) as common_name, sub.not_before as not_before, sub.not_after as not_after, encode(x509_serialNumber(sub.certificate), 'hex') as serial_number "
                + "from ( "
                + "select c.id as certificate_id, c.issuer_ca_id, cai.name_value, c.certIFICATE, x509_notBefore(c.certificate) as not_before, x509_notAfter(c.certificate) as not_after "
                + "from certificate_and_identities cai "
                + "join certificate c on c.id = cai.certificate_id "
                + "where plainto_tsquery('certwatch', ?) @@ identities(cai.certificate) "
                + "and cai.name_value ilike ('%' || ? || '%') "
                + "limit ?) sub "
                + "group by sub.certificate_id, sub.issuer_ca_id, sub.certificate, sub.not_before, sub.not_after "
                + ") "
                + "select array_to_string(ci.name_values, chr(10)) as name_value, ci.not_before as not_before, le.entry_timestamp as entry_timestamp, ci.not_after as not_after "
                + "from ci "
                + "left join lateral ( "
                + "select min(ctle.entry_timestamp) as entry_timestamp "
                + "from ct_log_entry ctle "
                + "where ctle.certificate_id = ci.id "
                + ") le on true "
                + "order by le.entry_timestamp desc nulls last, ci.not_before desc nulls last";
        List<CrtDomainCandidate> candidates = new ArrayList<>();
        long startedAt = System.currentTimeMillis();
        int sqlRowCount = 0;
        int expandedDomainCount = 0;
        int normalizedDomainCount = 0;
        int expiredFilteredCount = 0;
        DriverManager.setLoginTimeout(10);
        try (Connection connection = DriverManager.getConnection(jdbcUrl, "guest", "");
             PreparedStatement statement = connection.prepareStatement(sql)) {
            long connectedAt = System.currentTimeMillis();
            log.info("crt.sh PostgreSQL连接成功，domain={}, connectElapsedMs={}", fullDomain, connectedAt - startedAt);
            statement.setQueryTimeout(20);
            statement.setString(1, fullDomain);
            statement.setString(2, fullDomain);
            statement.setInt(3, candidateLimit);
            log.info("crt.sh PostgreSQL开始执行SQL，domain={}, queryElapsedMs={}, limit={}", fullDomain, System.currentTimeMillis() - startedAt, candidateLimit);
            try (ResultSet resultSet = statement.executeQuery()) {
                log.info("crt.sh PostgreSQL SQL已返回结果集，domain={}, queryReturnedElapsedMs={}", fullDomain, System.currentTimeMillis() - startedAt);
                while (resultSet.next()) {
                    sqlRowCount++;
                    String nameValue = resultSet.getString("name_value");
                    LocalDateTime notBefore = toLocalDateTime(resultSet.getTimestamp("not_before"));
                    LocalDateTime entryTimestamp = toLocalDateTime(resultSet.getTimestamp("entry_timestamp"));
                    LocalDateTime notAfter = toLocalDateTime(resultSet.getTimestamp("not_after"));
                    for (String domain : splitCrtDbNameValues(nameValue)) {
                        expandedDomainCount++;
                        String normalizedDomain = normalizeCrtShDomain(domain, fullDomain);
                        if (!StringUtils.hasText(normalizedDomain)) {
                            continue;
                        }
                        normalizedDomainCount++;
                        candidates.add(new CrtDomainCandidate(normalizedDomain, notBefore, entryTimestamp, notAfter));
                    }
                }
            }
            log.info("crt.sh PostgreSQL查询完成，domain={}, totalElapsedMs={}, sqlRowCount={}, expandedDomainCount={}, normalizedDomainCount={}, rawCandidateCount={}", fullDomain, System.currentTimeMillis() - startedAt, sqlRowCount, expandedDomainCount, normalizedDomainCount, candidates.size());
        } catch (SQLException ex) {
            String diagnostic = buildSqlExceptionMessage(ex);
            log.error("crt.sh PostgreSQL连接或查询异常，domain={}, diagnostic={}", fullDomain, diagnostic, ex);
            throw new BusinessException(500, "crt.sh数据库查询失败：" + StrUtil.maxLength(diagnostic, 400));
        }
        if (candidates.isEmpty()) {
            return List.of();
        }
        Map<String, CrtDomainCandidate> deduplicated = new LinkedHashMap<>();
        LocalDateTime nowTime = LocalDateTime.now();
        for (CrtDomainCandidate candidate : candidates) {
            if (candidate == null || !StringUtils.hasText(candidate.domain())) {
                continue;
            }
            if (candidate.notAfter() == null || !candidate.notAfter().isAfter(nowTime)) {
                expiredFilteredCount++;
                continue;
            }
            CrtDomainCandidate current = deduplicated.get(candidate.domain());
            if (current == null || compareCrtCandidate(candidate, current) < 0) {
                deduplicated.put(candidate.domain(), candidate);
            }
        }
        log.info("crt.sh PostgreSQL结果过滤完成，domain={}, expiredFilteredCount={}, deduplicatedCount={}, requestedMaxDomainCount={}", fullDomain, expiredFilteredCount, deduplicated.size(), maxDomainCount);
        return deduplicated.values().stream()
                .sorted(this::compareCrtCandidate)
                .limit(maxDomainCount)
                .toList();
    }

    private String buildSqlExceptionMessage(SQLException exception) {
        List<String> parts = new ArrayList<>();
        SQLException current = exception;
        int depth = 0;
        while (current != null && depth < 5) {
            StringBuilder builder = new StringBuilder();
            if (depth > 0) {
                builder.append("cause").append(depth).append(": ");
            }
            if (StringUtils.hasText(current.getSQLState())) {
                builder.append("SQLState=").append(current.getSQLState()).append(", ");
            }
            if (current.getErrorCode() != 0) {
                builder.append("ErrorCode=").append(current.getErrorCode()).append(", ");
            }
            builder.append("Message=").append(defaultText(current.getMessage()));
            parts.add(builder.toString());
            current = current.getNextException();
            depth++;
        }
        Throwable cause = exception.getCause();
        if (cause != null && StringUtils.hasText(cause.getMessage())) {
            parts.add("Cause=" + cause.getClass().getSimpleName() + ": " + defaultText(cause.getMessage()));
        }
        return String.join(" | ", parts);
    }

    private List<String> splitCrtDbNameValues(String value) {
        if (!StringUtils.hasText(value)) {
            return List.of();
        }
        return Arrays.stream(value.split("[\\n,]"))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
    }

    private LocalDateTime toLocalDateTime(java.sql.Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }

    private List<CrtDomainCandidate> parseCrtShDomains(String body, String baseDomain, int maxDomainCount) {
        if (!StringUtils.hasText(body)) {
            return List.of();
        }
        JSONArray array;
        try {
            array = JSONUtil.parseArray(body);
        } catch (Exception ex) {
            throw new BusinessException(500, "crt.sh响应解析失败");
        }
        Map<String, CrtDomainCandidate> candidates = new LinkedHashMap<>();
        LocalDateTime nowTime = LocalDateTime.now();
        for (Object item : array) {
            if (!(item instanceof JSONObject jsonObject)) {
                continue;
            }
            LocalDateTime notAfter = parseDateTimeText(jsonObject.getStr("not_after"));
            if (notAfter == null || !notAfter.isAfter(nowTime)) {
                continue;
            }
            LocalDateTime notBefore = parseDateTimeText(jsonObject.getStr("not_before"));
            LocalDateTime entryTimestamp = parseDateTimeText(jsonObject.getStr("entry_timestamp"));
            for (String domain : splitCsv(jsonObject.getStr("name_value"))) {
                String normalizedDomain = normalizeCrtShDomain(domain, baseDomain);
                if (!StringUtils.hasText(normalizedDomain)) {
                    continue;
                }
                CrtDomainCandidate current = candidates.get(normalizedDomain);
                CrtDomainCandidate incoming = new CrtDomainCandidate(normalizedDomain, notBefore, entryTimestamp, notAfter);
                if (current == null || compareCrtCandidate(incoming, current) < 0) {
                    candidates.put(normalizedDomain, incoming);
                }
            }
        }
        return candidates.values().stream()
                .sorted(this::compareCrtCandidate)
                .limit(maxDomainCount)
                .toList();
    }

    private int compareCrtCandidate(CrtDomainCandidate left, CrtDomainCandidate right) {
        return Comparator
                .comparing(CrtDomainCandidate::notBefore, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(CrtDomainCandidate::entryTimestamp, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(CrtDomainCandidate::domain, Comparator.nullsLast(String::compareTo))
                .compare(left, right);
    }

    private String normalizeCrtShDomain(String domain, String baseDomain) {
        String value = defaultText(domain).trim().toLowerCase();
        if (!StringUtils.hasText(value)) {
            return null;
        }
        if (value.startsWith("*.")) {
            value = value.substring(2);
        }
        if (value.endsWith(".")) {
            value = value.substring(0, value.length() - 1);
        }
        if (!Objects.equals(value, baseDomain) && !value.endsWith("." + baseDomain)) {
            return null;
        }
        return value;
    }

    private String toPrefix(Subdomain subdomain, String fullDomain) {
        if (subdomain == null || !StringUtils.hasText(subdomain.getFullDomain())) {
            return null;
        }
        String baseDomain = defaultText(subdomain.getFullDomain()).trim().toLowerCase();
        String value = defaultText(fullDomain).trim().toLowerCase();
        if (!StringUtils.hasText(value)) {
            return null;
        }
        if (Objects.equals(value, baseDomain)) {
            return "@";
        }
        String suffix = "." + baseDomain;
        if (!value.endsWith(suffix)) {
            return null;
        }
        return normalizeHostRecord(value.substring(0, value.length() - suffix.length()));
    }

    private LocalDateTime parseDateTimeText(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return LocalDateTime.parse(value.trim());
        } catch (Exception ex) {
            return null;
        }
    }

    private boolean isChallengePage(ScanPayload payload) {
        if (payload == null) {
            return false;
        }
        return containsChallengeText(pageText(payload));
    }

    private boolean canScheduleRegularDelayedRescan(ContentReviewTask task) {
        if (task == null) {
            return false;
        }
        if (getInt("content_review_scan_mode", 1) != 1) {
            return false;
        }
        if (!getBoolean("content_review_regular_delayed_rescan_enabled", false)) {
            return false;
        }
        int retryCount = task.getRetryCount() == null ? 0 : task.getRetryCount();
        if (retryCount > 0 || !Objects.equals(task.getTaskSource(), 1)) {
            return false;
        }
        return !resolveTaskPrefixes(task).isEmpty();
    }

    private boolean isRegularDelayedRescanConfirmation(ContentReviewTask task) {
        if (task == null) {
            return false;
        }
        if (getInt("content_review_scan_mode", 1) != 1) {
            return false;
        }
        if (!getBoolean("content_review_regular_delayed_rescan_enabled", false)) {
            return false;
        }
        if (!Objects.equals(task.getTaskSource(), 1)) {
            return false;
        }
        int retryCount = task.getRetryCount() == null ? 0 : task.getRetryCount();
        return retryCount > 0;
    }

    private boolean shouldMarkPlaceholderAbnormal(boolean confirmPlaceholderAbnormal, ScanPayload payload) {
        if (confirmPlaceholderAbnormal) {
            return true;
        }
        return isLegacyAbnormalPage(payload);
    }

    private boolean isLegacyAbnormalPage(ScanPayload payload) {
        if (payload != null && payload.httpStatus() != null && payload.httpStatus() >= 400) {
            return true;
        }
        return isChallengePage(payload);
    }

    private String placeholderAbnormalMessage(boolean confirmPlaceholderAbnormal, ScanPayload payload) {
        if (confirmPlaceholderAbnormal) {
            return "重扫后仍为默认页、404、跳转或空内容";
        }
        if (isChallengePage(payload)) {
            return "页面疑似人机验证或安全拦截";
        }
        return null;
    }

    private boolean isFetchFailurePage(ScanPayload payload) {
        if (payload == null || payload.httpStatus() == null || payload.httpStatus() <= 0) {
            return true;
        }
        String text = pageText(payload);
        if (!containsAny(text, FETCH_FAILURE_MARKERS)) {
            return false;
        }
        long size = payload.size() == null ? 0L : payload.size();
        return payload.httpStatus() >= 400 || size < 16L * 1024L || text.length() < 1200;
    }

    private boolean isRescanPlaceholderPage(ScanPayload payload) {
        if (payload == null || isFetchFailurePage(payload)) {
            return false;
        }
        if (payload.httpStatus() != null && payload.httpStatus() == 404) {
            return true;
        }
        if (isChallengePage(payload) || isRedirectJumpPage(payload) || isEmptyOrDashPage(payload)) {
            return true;
        }
        return isSmallDefaultPage(payload);
    }

    private boolean isSmallDefaultPage(ScanPayload payload) {
        long size = payload.size() == null ? 0L : payload.size();
        if (size >= PLACEHOLDER_PAGE_MAX_BYTES) {
            return false;
        }
        return containsAny(pageText(payload), DEFAULT_PAGE_MARKERS);
    }

    private boolean isRedirectJumpPage(ScanPayload payload) {
        long size = payload.size() == null ? 0L : payload.size();
        if (size >= PLACEHOLDER_PAGE_MAX_BYTES) {
            return false;
        }
        String html = defaultText(payload.html()).toLowerCase();
        String text = pageText(payload);
        return html.contains("http-equiv=\"refresh\"")
                || html.contains("http-equiv='refresh'")
                || html.contains("http-equiv=refresh")
                || text.contains("正在跳转")
                || text.contains("页面跳转中")
                || text.contains("秒后跳转")
                || text.contains("秒后自动");
    }

    private boolean isEmptyOrDashPage(ScanPayload payload) {
        if (!isReviewableDocument(payload)) {
            return false;
        }
        return isDashOrBlank(pageText(payload));
    }

    private boolean isDashOrBlank(String text) {
        String normalized = normalizeContentText(text);
        if (!StringUtils.hasText(normalized)) {
            return true;
        }
        return "-".equals(normalized.replace(" ", ""));
    }

    private boolean isReviewableDocument(ScanPayload payload) {
        if (payload == null || isStaticResourcePath(pathFromUrl(payload.url()))) {
            return false;
        }
        return isHtmlContentType(payload.contentType());
    }

    private String pathFromUrl(String url) {
        if (!StringUtils.hasText(url)) {
            return "";
        }
        try {
            return defaultText(URI.create(url).getPath());
        } catch (Exception ex) {
            return "";
        }
    }

    private String pageText(ScanPayload payload) {
        if (payload == null) {
            return "";
        }
        return (defaultText(payload.title()) + " " + defaultText(payload.plainText())).toLowerCase();
    }

    private boolean containsAny(String text, List<String> markers) {
        if (!StringUtils.hasText(text) || markers == null) {
            return false;
        }
        for (String marker : markers) {
            if (text.contains(marker)) {
                return true;
            }
        }
        return false;
    }

    private boolean isHtmlContentType(String contentType) {
        String value = defaultText(contentType).toLowerCase();
        return !StringUtils.hasText(value)
                || value.contains("text/html")
                || value.contains("application/xhtml+xml")
                || value.contains("text/plain");
    }

    private boolean isFollowableLink(String link) {
        String value = defaultText(link).trim().toLowerCase();
        return StringUtils.hasText(value)
                && !value.startsWith("javascript:")
                && !value.startsWith("mailto:")
                && !value.startsWith("tel:")
                && !value.startsWith("#");
    }

    private String normalizeFollowUrl(URI resolved) {
        try {
            URI normalized = new URI(
                    resolved.getScheme(),
                    resolved.getUserInfo(),
                    resolved.getHost(),
                    resolved.getPort(),
                    resolved.getPath(),
                    resolved.getQuery(),
                    null
            );
            return normalized.toString();
        } catch (Exception ex) {
            return resolved.toString();
        }
    }

    private boolean isStaticResourcePath(String path) {
        String value = defaultText(path).toLowerCase();
        return value.endsWith(".js")
                || value.endsWith(".css")
                || value.endsWith(".png")
                || value.endsWith(".jpg")
                || value.endsWith(".jpeg")
                || value.endsWith(".gif")
                || value.endsWith(".svg")
                || value.endsWith(".ico")
                || value.endsWith(".webp")
                || value.endsWith(".pdf")
                || value.endsWith(".zip")
                || value.endsWith(".rar")
                || value.endsWith(".mp4")
                || value.endsWith(".mp3")
                || value.endsWith(".woff")
                || value.endsWith(".woff2")
                || value.endsWith(".ttf")
                || value.endsWith(".eot")
                || value.endsWith(".otf")
                || value.endsWith(".map")
                || value.endsWith(".wasm");
    }

    private ContentReviewTaskVO toTaskVO(ContentReviewTask task, Subdomain subdomain) {
        ContentReviewTaskVO vo = new ContentReviewTaskVO();
        vo.setId(task.getId());
        vo.setSubdomainId(task.getSubdomainId());
        vo.setFullDomain(subdomain != null ? subdomain.getFullDomain() : null);
        vo.setNsTask(isNsTask(task));
        vo.setTargetPrefixes(task.getTargetPrefixes());
        vo.setCurrentUrl(resolveCurrentTaskUrl(task, subdomain));
        vo.setTaskStatus(task.getTaskStatus());
        vo.setScannedPages(task.getScannedPages());
        vo.setScannedBytes(task.getScannedBytes());
        vo.setQueuedAt(task.getQueuedAt());
        vo.setNextScanAt(task.getNextScanAt());
        vo.setStartedAt(task.getStartedAt());
        vo.setFinishedAt(task.getFinishedAt());
        vo.setLastError(task.getLastError());
        if (task.getStartedAt() != null) {
            LocalDateTime end = task.getFinishedAt() != null ? task.getFinishedAt() : LocalDateTime.now();
            vo.setElapsedSeconds(Duration.between(task.getStartedAt(), end).getSeconds());
        }
        return vo;
    }

    private ContentScanRecordVO toRecordVO(ContentScanRecord record, Map<Long, User> userMap, Map<Long, List<ContentScanHit>> hitMap) {
        ContentScanRecordVO vo = new ContentScanRecordVO();
        vo.setId(record.getId());
        vo.setSubdomainId(record.getSubdomainId());
        vo.setUserId(record.getUserId());
        User user = userMap.get(record.getUserId());
        vo.setUsername(user != null ? user.getUsername() : null);
        vo.setFullDomain(record.getFullDomain());
        vo.setScanUrl(record.getScanUrl());
        vo.setHttpStatus(record.getHttpStatus());
        vo.setScanResult(record.getScanResult());
        vo.setKeywordHitCount(record.getKeywordHitCount());
        vo.setPageCount(record.getPageCount());
        vo.setTrafficBytes(record.getTrafficBytes());
        vo.setPageTitle(record.getPageTitle());
        vo.setPlainTextContent(record.getPlainTextContent());
        vo.setErrorMessage(record.getErrorMessage());
        vo.setHandled(record.getHandled());
        vo.setHandledAt(record.getHandledAt());
        vo.setScanTime(record.getScanTime());
        List<ContentScanHitVO> hits = hitMap.getOrDefault(record.getId(), List.of())
                .stream().map(item -> {
                    ContentScanHitVO hitVO = new ContentScanHitVO();
                    hitVO.setId(item.getId());
                    hitVO.setKeyword(item.getKeyword());
                    hitVO.setSnippetContent(item.getSnippetContent());
                    hitVO.setExtendedContent(item.getExtendedContent());
                    hitVO.setHitCount(item.getHitCount());
                    return hitVO;
                }).toList();
        vo.setHits(hits);
        return vo;
    }

    private Map<Long, User> loadUserMap(List<ContentScanRecord> records) {
        List<Long> userIds = records.stream().map(ContentScanRecord::getUserId).filter(Objects::nonNull).distinct().toList();
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(User::getId, item -> item));
    }

    private Map<Long, List<ContentScanHit>> loadHitMap(List<ContentScanRecord> records) {
        List<Long> recordIds = records.stream().map(ContentScanRecord::getId).filter(Objects::nonNull).toList();
        if (recordIds.isEmpty()) {
            return Map.of();
        }
        return contentScanHitMapper.selectList(new LambdaQueryWrapper<ContentScanHit>()
                        .in(ContentScanHit::getScanRecordId, recordIds)
                        .orderByAsc(ContentScanHit::getId))
                .stream()
                .collect(Collectors.groupingBy(ContentScanHit::getScanRecordId, LinkedHashMap::new, Collectors.toList()));
    }

    private List<Map<String, Object>> buildStatistics(LocalDate from, LocalDate to, List<Map<String, Object>> aggregatedRows) {
        List<Map<String, Object>> data = new ArrayList<>();
        Map<String, Map<String, Object>> byDate = new HashMap<>();
        if (aggregatedRows != null) {
            for (Map<String, Object> row : aggregatedRows) {
                if (row == null) {
                    continue;
                }
                Object statDate = row.get("statDate");
                if (statDate == null) {
                    continue;
                }
                byDate.put(String.valueOf(statDate), row);
            }
        }
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            String current = date.toString();
            Map<String, Object> row = byDate.get(current);
            Map<String, Object> item = new HashMap<>();
            item.put("date", current);
            item.put("domainCount", asLong(row == null ? null : row.get("domainCount")));
            item.put("pageCount", asLong(row == null ? null : row.get("pageCount")));
            item.put("passCount", asLong(row == null ? null : row.get("passCount")));
            item.put("errorCount", asLong(row == null ? null : row.get("errorCount")));
            item.put("suspiciousCount", asLong(row == null ? null : row.get("suspiciousCount")));
            item.put("violationCount", asLong(row == null ? null : row.get("violationCount")));
            item.put("trafficBytes", asLong(row == null ? null : row.get("trafficBytes")));
            data.add(item);
        }
        return data;
    }

    private Map<String, Object> defaultMap(Map<String, Object> map) {
        return map == null ? Map.of() : map;
    }

    private long asLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Long longValue) {
            return longValue;
        }
        if (value instanceof Integer integerValue) {
            return integerValue.longValue();
        }
        if (value instanceof BigInteger bigInteger) {
            return bigInteger.longValue();
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception ignored) {
            return 0L;
        }
    }

    private List<ContentReviewTask> resolveVisibleTasks(List<ContentReviewTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return List.of();
        }
        List<ContentReviewTask> activeTasks = tasks.stream().filter(this::isTaskInProgress).toList();
        List<ContentReviewTask> terminalTasks = tasks.stream()
                .filter(this::isTaskTerminal)
                .sorted(Comparator.comparing(ContentReviewTask::getFinishedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(ContentReviewTask::getQueuedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(3)
                .toList();
        List<ContentReviewTask> result = new ArrayList<>(activeTasks);
        result.addAll(terminalTasks);
        return result;
    }

    private int getRuntimeStatus(double progressPercent) {
        if (!getBoolean("content_review_enabled", false)) {
            return 2;
        }
        return progressPercent < 100D ? 1 : 0;
    }

    private double calculateProgress(List<ContentReviewTask> tasks) {
        if (tasks.isEmpty()) {
            return 100D;
        }
        long finished = tasks.stream().filter(this::isTaskTerminal).count();
        return Math.min(100D, finished * 100D / tasks.size());
    }

    private boolean isTaskTerminal(ContentReviewTask task) {
        return task != null && List.of(2, 3, 4).contains(task.getTaskStatus());
    }

    private boolean isTaskInProgress(ContentReviewTask task) {
        return task != null && !isTaskTerminal(task);
    }

    private boolean isNsTask(ContentReviewTask task) {
        return task != null && Objects.equals(task.getNsTask(), 1);
    }

    private String resolveCurrentTaskUrl(ContentReviewTask task, Subdomain subdomain) {
        if (task == null) {
            return null;
        }
        if (StringUtils.hasText(task.getCurrentUrl())) {
            return task.getCurrentUrl();
        }
        if (isNsTask(task) && subdomain != null) {
            return buildBaseUrl(subdomain, List.of("@"));
        }
        if (subdomain == null || !isTaskInProgress(task)) {
            return task.getCurrentUrl();
        }
        return buildBaseUrl(subdomain, resolveTaskPrefixes(task));
    }

    private long estimateRemainingSeconds(int pendingTaskCount) {
        return (long) pendingTaskCount * getInt("content_review_timeout_seconds", 15);
    }

    private void upsertConfigs(Map<String, String> values) {
        for (Map.Entry<String, String> entry : values.entrySet()) {
            SystemConfig config = systemConfigMapper.selectOne(new LambdaQueryWrapper<SystemConfig>()
                    .eq(SystemConfig::getConfigKey, entry.getKey())
                    .last("limit 1"));
            if (config == null) {
                config = new SystemConfig();
                config.setConfigKey(entry.getKey());
                config.setConfigValue(entry.getValue());
                config.setConfigType("text");
                config.setCategory("content_review");
                config.setDescription(entry.getKey());
                config.setSortOrder(300);
                systemConfigMapper.insert(config);
            } else {
                config.setConfigValue(entry.getValue());
                systemConfigMapper.updateById(config);
            }
            configCache.put(entry.getKey(), new CachedConfigValue(entry.getValue(), System.currentTimeMillis() + CONFIG_CACHE_MILLIS));
        }
    }

    private void upsertRuntimeStates(Map<String, String> values) {
        upsertConfigs(values);
    }

    private LocalDateTime getRuntimeDateTime(String key) {
        return getDateTime(key);
    }

    private long getRuntimeLong(String key, long defaultValue) {
        return getLong(key, defaultValue);
    }

    private List<String> contentReviewConfigKeys() {
        return List.of(
                "content_review_enabled",
                "content_review_timeout_seconds",
                "content_review_pass_record_retention",
                "content_review_scan_mode",
                "content_review_ns_scan_mode",
                "content_review_ns_crt_request_mode",
                "content_review_subdomain_prefixes",
                "content_review_operation_delay_seconds",
                "content_review_ns_operation_delay_minutes",
                "content_review_ns_delayed_rescan_enabled",
                "content_review_regular_delayed_rescan_enabled",
                "content_review_ns_crt_proxy_enabled",
                "content_review_ns_crt_retry_count",
                "content_review_ns_crt_max_domain_count",
                "content_review_min_task_count",
                "content_review_min_task_interval_seconds",
                "content_review_auto_paths",
                "content_review_suspicious_threshold",
                "content_review_violation_threshold",
                "content_review_violation_action",
                "content_review_redirect_follow_enabled",
                "content_review_url_follow_enabled",
                "content_review_max_url_follow_count",
                "content_review_redirect_max_count",
                "content_review_proxy_enabled",
                "content_review_proxy_provider",
                "content_review_proxy_host",
                "content_review_proxy_port",
                "content_review_proxy_username",
                "content_review_proxy_password",
                "content_review_keywords",
                "content_review_domain_whitelist");
    }

    private int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(getString(key, String.valueOf(defaultValue)).trim());
        } catch (Exception ex) {
            return defaultValue;
        }
    }

    private long getLong(String key, long defaultValue) {
        try {
            return Long.parseLong(getString(key, String.valueOf(defaultValue)).trim());
        } catch (Exception ex) {
            return defaultValue;
        }
    }

    private boolean getBoolean(String key, boolean defaultValue) {
        String value = defaultText(getString(key, String.valueOf(defaultValue))).trim().toLowerCase();
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        if (List.of("true", "1", "yes", "on").contains(value)) {
            return true;
        }
        if (List.of("false", "0", "no", "off").contains(value)) {
            return false;
        }
        return defaultValue;
    }

    private String getString(String key, String defaultValue) {
        long now = System.currentTimeMillis();
        CachedConfigValue cached = configCache.get(key);
        if (cached != null && cached.expireAt >= now) {
            return cached.value;
        }
        SystemConfig config = systemConfigMapper.selectOne(new LambdaQueryWrapper<SystemConfig>()
                .eq(SystemConfig::getConfigKey, key)
                .last("limit 1"));
        String value = config != null ? config.getConfigValue() : defaultValue;
        configCache.put(key, new CachedConfigValue(value, now + CONFIG_CACHE_MILLIS));
        return value;
    }

    private record CachedConfigValue(String value, long expireAt) {
    }

    private int nullSafe(Integer value, int defaultValue) {
        return value == null ? defaultValue : value;
    }

    private String defaultText(String value) {
        return value == null ? "" : value;
    }

    private String toBooleanText(Integer value, boolean defaultValue) {
        boolean booleanValue = value == null ? defaultValue : value == 1;
        return String.valueOf(booleanValue);
    }

    private String joinList(List<String> list) {
        return list == null ? "" : list.stream().filter(StringUtils::hasText).collect(Collectors.joining("\n"));
    }

    private List<String> splitCsv(String text) {
        return Arrays.stream(defaultText(text).split("[,\n]"))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
    }

    private Set<String> parseLineSet(String text) {
        return new HashSet<>(splitCsv(text));
    }

    private DomainWhitelistRules parseDomainWhitelistRules(String text) {
        Set<String> exactSkippedDomains = new LinkedHashSet<>();
        Set<String> wildcardSkippedDomains = new LinkedHashSet<>();
        Map<String, Set<String>> exactIgnoredKeywords = new LinkedHashMap<>();
        Map<String, Set<String>> wildcardIgnoredKeywords = new LinkedHashMap<>();
        for (String rawRule : splitCsv(text)) {
            String rule = defaultText(rawRule).trim().toLowerCase();
            if (!StringUtils.hasText(rule)) {
                continue;
            }
            int separatorIndex = rule.indexOf(':');
            String domainPart = separatorIndex >= 0 ? rule.substring(0, separatorIndex).trim() : rule;
            if (!StringUtils.hasText(domainPart)) {
                continue;
            }
            List<String> keywordParts = separatorIndex >= 0
                    ? Arrays.stream(rule.substring(separatorIndex + 1).split(":"))
                    .map(String::trim)
                    .filter(StringUtils::hasText)
                    .toList()
                    : List.of();
            boolean wildcard = domainPart.startsWith("*.");
            String normalizedDomain = wildcard ? domainPart.substring(2).trim() : domainPart;
            if (!StringUtils.hasText(normalizedDomain)) {
                continue;
            }
            if (keywordParts.isEmpty()) {
                if (wildcard) {
                    wildcardSkippedDomains.add(normalizedDomain);
                } else {
                    exactSkippedDomains.add(normalizedDomain);
                }
                continue;
            }
            Map<String, Set<String>> target = wildcard ? wildcardIgnoredKeywords : exactIgnoredKeywords;
            target.computeIfAbsent(normalizedDomain, key -> new LinkedHashSet<>()).addAll(keywordParts);
        }
        return new DomainWhitelistRules(exactSkippedDomains, wildcardSkippedDomains, exactIgnoredKeywords, wildcardIgnoredKeywords);
    }

    private boolean shouldSkipDomainScan(Subdomain subdomain, DomainWhitelistRules rules) {
        String fullDomain = normalizeFullDomain(subdomain == null ? null : subdomain.getFullDomain());
        if (!StringUtils.hasText(fullDomain) || rules == null) {
            return false;
        }
        if (rules.exactSkippedDomains().contains(fullDomain)) {
            return true;
        }
        return rules.wildcardSkippedDomains().stream().anyMatch(baseDomain -> fullDomain.endsWith("." + baseDomain));
    }

    private Set<String> resolveIgnoredKeywords(Subdomain subdomain, DomainWhitelistRules rules) {
        String fullDomain = normalizeFullDomain(subdomain == null ? null : subdomain.getFullDomain());
        if (!StringUtils.hasText(fullDomain) || rules == null) {
            return Set.of();
        }
        LinkedHashSet<String> ignored = new LinkedHashSet<>();
        ignored.addAll(rules.exactIgnoredKeywords().getOrDefault(fullDomain, Set.of()));
        rules.wildcardIgnoredKeywords().forEach((baseDomain, keywords) -> {
            if (fullDomain.endsWith("." + baseDomain)) {
                ignored.addAll(keywords);
            }
        });
        return ignored;
    }

    private String normalizeFullDomain(String value) {
        String normalized = defaultText(value).trim().toLowerCase();
        if (normalized.endsWith(".")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private LocalDateTime getDateTime(String key) {
        String value = getString(key, "").trim();
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return LocalDateTime.parse(value);
        } catch (Exception ex) {
            return null;
        }
    }

    private record ScanPayload(String url, Integer httpStatus, String title, String html, String plainText, Long size, String contentType) {
    }

    private record HitPayload(String keyword, String snippet, String extended, Integer count) {
    }

    private record ReviewAlert(String url, Integer hitCount) {
    }

    private record FetchStep(ScanPayload payload, String nextUrl, Integer redirectCount) {
    }

    private record ClaimedTask(ContentReviewTask task, Subdomain subdomain) {
    }

    private record ProgressSnapshot(long flushAtMillis, String currentUrl, int scannedPages, long scannedBytes) {
    }

    private record QueuedScanTarget(Long recordId, Long subdomainId, List<String> targetPrefixes, boolean nsTask) {
    }

    private record CrtDomainCandidate(String domain, LocalDateTime notBefore, LocalDateTime entryTimestamp, LocalDateTime notAfter) {
    }

    private record DomainWhitelistRules(Set<String> exactSkippedDomains,
                                        Set<String> wildcardSkippedDomains,
                                        Map<String, Set<String>> exactIgnoredKeywords,
                                        Map<String, Set<String>> wildcardIgnoredKeywords) {
    }

    private record ProxyConfig(String host, int port, String username, String password) {
    }
}
