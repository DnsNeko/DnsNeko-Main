package com.dnsneko.backend.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.constant.DomainStatusConstants;
import com.dnsneko.backend.dto.DnsRecordRequest;
import com.dnsneko.backend.dto.UpdateDnsRemarkRequest;
import com.dnsneko.backend.entity.DnsRecord;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.DnsRecordMapper;
import com.dnsneko.backend.mapper.RootDomainMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.util.DnsRecordValidationUtil;
import com.dnsneko.backend.vo.DnsRecordVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * DNS记录服务类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DnsRecordService {

    private static final int DEFAULT_SUBDOMAIN_DNS_RECORD_LIMIT = 100;

    private final DnsRecordMapper dnsRecordMapper;
    private final SubdomainMapper subdomainMapper;
    private final RootDomainMapper rootDomainMapper;
    private final DomainLifecycleService domainLifecycleService;
    private final DnsSyncService dnsSyncService;
    private final UserRestrictionService userRestrictionService;
    private final SystemConfigService systemConfigService;
    private final ContentReviewService contentReviewService;
    private final DnsApiCacheService dnsApiCacheService;
    private final WhoisCacheService whoisCacheService;
    private final AliasRecordPolicyService aliasRecordPolicyService;
    private final PowerDnsGeoLineCatalog powerDnsGeoLineCatalog;

    /**
     * 获取DNS记录列表
     */
    public IPage<DnsRecordVO> getDnsList(Long userId, Long domainId, Integer page, Integer size, String type, String line, Integer status, String keyword) {
        // 检查域名权限
        checkDomainAccess(userId, domainId);

        Page<DnsRecord> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<DnsRecord> query = new LambdaQueryWrapper<>();
        query.eq(DnsRecord::getSubdomainId, domainId);
        query.eq(DnsRecord::getDeleted, 0);

        if (type != null && !type.isEmpty()) {
            query.eq(DnsRecord::getRecordType, type);
        }

        if (line != null && !line.isEmpty()) {
            query.eq(DnsRecord::getLine, line);
        }

        if (status != null) {
            query.eq(DnsRecord::getStatus, status);
        }
        
        if (keyword != null && !keyword.isEmpty()) {
            query.and(wrapper -> wrapper
                .like(DnsRecord::getHostRecord, keyword)
                .or()
                .like(DnsRecord::getRecordValue, keyword)
            );
        }
        
        query.orderByDesc(DnsRecord::getId);
        
        IPage<DnsRecord> result = dnsRecordMapper.selectPage(pageParam, query);
        
        return result.convert(item -> {
            DnsRecordVO vo = new DnsRecordVO();
            BeanUtil.copyProperties(item, vo);
            vo.setName(item.getHostRecord());
            vo.setType(item.getRecordType());
            vo.setValue(item.getRecordValue());
            vo.setRecordSet(item.getRecordMode() != null && item.getRecordMode() == 1);
            vo.setLoadBalance(item.getLoadBalance());
            vo.setHealthCheckEnabled(item.getHealthCheckEnabled() != null && item.getHealthCheckEnabled() == 1);
            vo.setHealthCheckPort(item.getHealthCheckPort());
            return vo;
        });
    }

    /**
     * 添加DNS记录（上游优先：上游成功后才写本地）
     */
    public void addDnsRecord(Long userId, DnsRecordRequest request) {
        userRestrictionService.assertCanOperateDns(userId);
        // 检查域名权限
        Subdomain subdomain = checkDomainAccess(userId, request.getDomainId());
        RootDomain rootDomain = getRootDomain(subdomain.getRootDomainId());

        // 检查操作权限
        checkOperationPermission(subdomain);

        assertDnsRecordLimitNotExceeded(request.getDomainId());

        // 验证DNS记录字段
        validateDnsRecordFields(request, rootDomain, null, request.getDomainId());

        DnsRecord record = new DnsRecord();
        record.setSubdomainId(request.getDomainId());
        record.setHostRecord(request.getName());
        record.setRecordType(request.getType());
        record.setRecordMode(request.getRecordMode() != null ? request.getRecordMode() : 0);
        record.setLoadBalance(request.getLoadBalance());
        record.setHealthCheckEnabled(request.getHealthCheckEnabled() != null ? request.getHealthCheckEnabled() : 0);
        record.setHealthCheckPort(request.getHealthCheckPort());
        record.setRecordValue(request.getValue());
        record.setLine(request.getLine());
        record.setTtl(request.getTtl());
        record.setPriority(request.getPriority());
        record.setRemark(request.getRemark());
        record.setStatus(1); // 默认启用
        record.setDeleted(0);

        // 1. 先调上游；失败时抛出异常，本地不会写入
        String upstreamId = dnsSyncService.applyCreate(subdomain, rootDomain, record);
        record.setUpstreamRecordId(upstreamId);
        record.setSyncStatus(1);

        // 2. 上游成功后再写本地；写入失败则补偿删除上游，避免产生孤儿记录
        try {
            dnsRecordMapper.insert(record);
            dnsSyncService.registerEAliasTaskIfNeeded(subdomain, rootDomain, record);
        } catch (RuntimeException localErr) {
            log.error("本地保存DNS记录失败，尝试回滚上游 upstreamId={} subdomainId={}", upstreamId, subdomain.getId(), localErr);
            try {
                dnsSyncService.applyDelete(subdomain, rootDomain, upstreamId);
            } catch (Exception rollbackErr) {
                log.error("回滚上游记录失败，上游可能残留孤儿记录 upstreamId={} subdomainId={}，需后台对账清理", upstreamId, subdomain.getId(), rollbackErr);
            }
            throw BusinessException.keyed(500, "dns.record.save_failed", localErr.getMessage());
        }

        enqueueContentReviewIfNeeded(subdomain, List.of(record));
        dnsApiCacheService.evictDnsDataCaches();
        if (isNsRecordType(record.getRecordType())) {
            whoisCacheService.evictAll();
        }
    }

    private void assertDnsRecordLimitNotExceeded(Long domainId) {
        int limit = systemConfigService.getIntConfigValue("subdomain_dns_record_limit", DEFAULT_SUBDOMAIN_DNS_RECORD_LIMIT);
        long count = dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, domainId)
                .eq(DnsRecord::getDeleted, 0));
        if (count >= limit) {
            throw BusinessException.keyed(400, "dns.record.limit_reached_ticket");
        }
    }

    /**
     * 修改DNS记录（上游优先）
     */
    public void updateDnsRecord(Long userId, Long id, DnsRecordRequest request) {
        userRestrictionService.assertCanOperateDns(userId);
        DnsRecord existing = dnsRecordMapper.selectById(id);
        if (existing == null || existing.getDeleted() == 1) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }

        Subdomain subdomain = checkDomainAccess(userId, existing.getSubdomainId());
        RootDomain rootDomain = getRootDomain(subdomain.getRootDomainId());
        checkOperationPermission(subdomain);

        validateDnsRecordFields(request, rootDomain, id, existing.getSubdomainId());

        boolean shouldTriggerContentReview = shouldTriggerContentReviewOnUpdate(existing, request);

        // 构造期望状态（不污染 existing），上游成功后才落盘
        DnsRecord desired = new DnsRecord();
        BeanUtil.copyProperties(existing, desired);
        desired.setHostRecord(request.getName());
        desired.setRecordType(request.getType());
        desired.setRecordMode(request.getRecordMode() != null ? request.getRecordMode() : 0);
        desired.setLoadBalance(request.getLoadBalance());
        desired.setHealthCheckEnabled(request.getHealthCheckEnabled() != null ? request.getHealthCheckEnabled() : 0);
        desired.setHealthCheckPort(request.getHealthCheckPort());
        desired.setRecordValue(request.getValue());
        desired.setLine(request.getLine());
        desired.setTtl(request.getTtl());
        desired.setPriority(request.getPriority());
        desired.setRemark(request.getRemark());

        // 1. 先调上游（失败则抛出，本地保持原状）
        dnsSyncService.applyUpdate(subdomain, rootDomain, desired);

        // 2. 上游成功后写本地；写入失败则尝试将上游回滚到原值
        desired.setSyncStatus(1);
        desired.setSyncError(null);
        try {
            dnsRecordMapper.updateById(desired);
        } catch (RuntimeException localErr) {
            log.error("本地更新DNS记录失败，尝试回滚上游到原值 recordId={}", existing.getId(), localErr);
            try {
                dnsSyncService.applyUpdate(subdomain, rootDomain, existing);
            } catch (Exception rollbackErr) {
                log.error("回滚上游失败，上下游状态不一致 recordId={}，需后台对账修正", existing.getId(), rollbackErr);
            }
            throw BusinessException.keyed(500, "dns.record.save_failed", localErr.getMessage());
        }

        if (shouldTriggerContentReview) {
            enqueueContentReviewIfNeeded(subdomain, List.of(desired));
        }
        dnsApiCacheService.evictDnsDataCaches();
        if (isNsRecordType(existing.getRecordType()) || isNsRecordType(desired.getRecordType())) {
            whoisCacheService.evictAll();
        }
    }

    /**
     * 仅更新DNS记录备注（不调用上游DNS服务商）
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateDnsRemark(Long userId, Long id, UpdateDnsRemarkRequest request) {
        userRestrictionService.assertCanOperateDns(userId);
        DnsRecord record = dnsRecordMapper.selectById(id);
        if (record == null || record.getDeleted() == 1) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }
        
        // 检查域名权限
        Subdomain subdomain = checkDomainAccess(userId, record.getSubdomainId());
        
        // 仅更新备注字段
        record.setRemark(request.getRemark());
        dnsRecordMapper.updateById(record);
        dnsApiCacheService.evictDnsDataCaches();
    }

    /**
     * 删除DNS记录（上游优先：上游删除成功后才删本地）
     */
    public void deleteDnsRecord(Long userId, Long id) {
        userRestrictionService.assertCanOperateDns(userId);
        DnsRecord record = dnsRecordMapper.selectById(id);
        if (record == null || record.getDeleted() == 1) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }

        Subdomain subdomain = checkDomainAccess(userId, record.getSubdomainId());
        RootDomain rootDomain = getRootDomain(subdomain.getRootDomainId());
        checkOperationPermission(subdomain);

        // 1. 先调上游删除（已不存在视为成功）
        dnsSyncService.applyDeleteRecord(subdomain, rootDomain, record);

        // 2. 成功后再逻辑删除本地
        dnsRecordMapper.deleteById(id);
        dnsApiCacheService.evictDnsDataCaches();
        if (isNsRecordType(record.getRecordType())) {
            whoisCacheService.evictAll();
        }
    }

    public void deleteDnsRecordForDomain(Long userId, Long domainId, Long id) {
        DnsRecord record = dnsRecordMapper.selectById(id);
        if (record == null || record.getDeleted() == 1) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }
        if (!domainId.equals(record.getSubdomainId())) {
            throw BusinessException.keyed(400, "dns.record.not_belong_to_domain");
        }
        deleteDnsRecord(userId, id);
    }

    /**
     * 设置DNS记录状态（上游优先）
     */
    public void setDnsStatus(Long userId, Long id, Integer status) {
        userRestrictionService.assertCanOperateDns(userId);
        DnsRecord existing = dnsRecordMapper.selectById(id);
        if (existing == null || existing.getDeleted() == 1) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }

        Subdomain subdomain = checkDomainAccess(userId, existing.getSubdomainId());
        RootDomain rootDomain = getRootDomain(subdomain.getRootDomainId());
        checkOperationPermission(subdomain);

        DnsRecord desired = new DnsRecord();
        BeanUtil.copyProperties(existing, desired);
        desired.setStatus(status);

        // 1. 先调上游
        dnsSyncService.applyStatus(subdomain, rootDomain, desired);

        // 2. 上游成功后写本地
        desired.setSyncStatus(1);
        desired.setSyncError(null);
        dnsRecordMapper.updateById(desired);
        dnsApiCacheService.evictDnsDataCaches();
        if (isNsRecordType(existing.getRecordType())) {
            whoisCacheService.evictAll();
        }
    }

    /**
     * 批量设置DNS记录状态（上游优先、逐条处理，遇错误报告聚合结果）
     */
    public void batchSetDnsStatus(Long userId, Long domainId, List<Long> ids, Integer status) {
        userRestrictionService.assertCanOperateDns(userId);
        if (domainId == null) {
            throw BusinessException.keyed(400, "dns.domain.required");
        }
        if (ids == null || ids.isEmpty()) {
            throw BusinessException.keyed(400, "dns.record.select_required");
        }

        Subdomain subdomain = checkDomainAccess(userId, domainId);
        RootDomain rootDomain = getRootDomain(subdomain.getRootDomainId());
        checkOperationPermission(subdomain);

        List<DnsRecord> records = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, domainId)
                .eq(DnsRecord::getDeleted, 0)
                .in(DnsRecord::getId, ids));

        if (records.isEmpty()) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }

        applyPerRecord(records, record -> {
            DnsRecord desired = new DnsRecord();
            BeanUtil.copyProperties(record, desired);
            desired.setStatus(status);
            dnsSyncService.applyStatus(subdomain, rootDomain, desired);
            desired.setSyncStatus(1);
            desired.setSyncError(null);
            dnsRecordMapper.updateById(desired);
        });
        dnsApiCacheService.evictDnsDataCaches();
        if (containsNsRecord(records)) {
            whoisCacheService.evictAll();
        }
    }

    /**
     * 批量修改TTL（上游优先）
     */
    public void batchUpdateTtl(Long userId, Long domainId, List<Long> ids, Integer ttl) {
        userRestrictionService.assertCanOperateDns(userId);
        if (domainId == null) {
            throw BusinessException.keyed(400, "dns.domain.required");
        }
        if (ids == null || ids.isEmpty()) {
            throw BusinessException.keyed(400, "dns.record.select_required");
        }
        if (ttl == null || ttl <= 0) {
            throw BusinessException.keyed(400, "dns.record.ttl.required");
        }

        Subdomain subdomain = checkDomainAccess(userId, domainId);
        checkOperationPermission(subdomain);
        RootDomain rootDomain = getRootDomain(subdomain.getRootDomainId());

        int minTtl = rootDomain.getProviderMinTtl() != null ? rootDomain.getProviderMinTtl() : 60;
        int maxTtl = rootDomain.getProviderMaxTtl() != null ? rootDomain.getProviderMaxTtl() : 86400;
        if (ttl < minTtl || ttl > maxTtl) {
            throw BusinessException.keyed(400, "dns.record.ttl.range", minTtl, maxTtl);
        }

        List<DnsRecord> records = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, domainId)
                .eq(DnsRecord::getDeleted, 0)
                .in(DnsRecord::getId, ids));

        if (records.isEmpty()) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }

        applyPerRecord(records, record -> {
            DnsRecord desired = new DnsRecord();
            BeanUtil.copyProperties(record, desired);
            desired.setTtl(ttl);
            dnsSyncService.applyUpdate(subdomain, rootDomain, desired);
            desired.setSyncStatus(1);
            desired.setSyncError(null);
            dnsRecordMapper.updateById(desired);
        });
        enqueueContentReviewIfNeeded(subdomain, records);
        dnsApiCacheService.evictDnsDataCaches();
    }

    /**
     * 批量修改解析线路（上游优先）
     */
    public void batchUpdateLine(Long userId, Long domainId, List<Long> ids, String line) {
        userRestrictionService.assertCanOperateDns(userId);
        if (domainId == null) {
            throw BusinessException.keyed(400, "dns.domain.required");
        }
        if (ids == null || ids.isEmpty()) {
            throw BusinessException.keyed(400, "dns.record.select_required");
        }
        if (line == null || line.trim().isEmpty()) {
            throw BusinessException.keyed(400, "dns.line.required");
        }

        Subdomain subdomain = checkDomainAccess(userId, domainId);
        checkOperationPermission(subdomain);
        RootDomain rootDomain = getRootDomain(subdomain.getRootDomainId());
        validateRecordLine(rootDomain, line.trim());

        List<DnsRecord> records = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, domainId)
                .eq(DnsRecord::getDeleted, 0)
                .in(DnsRecord::getId, ids));

        if (records.isEmpty()) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }

        final String finalLine = line.trim();
        applyPerRecord(records, record -> {
            if (isNsRecordType(record.getRecordType())) {
                throw BusinessException.keyed(400, "dns.record.ns_line_change_unsupported");
            }
            DnsRecord desired = new DnsRecord();
            BeanUtil.copyProperties(record, desired);
            desired.setLine(finalLine);
            dnsSyncService.applyUpdate(subdomain, rootDomain, desired);
            desired.setSyncStatus(1);
            desired.setSyncError(null);
            dnsRecordMapper.updateById(desired);
        });
        dnsApiCacheService.evictDnsDataCaches();
    }

    /**
     * 批量删除DNS记录（上游优先：逐条上游删除成功后删本地）
     */
    public void batchDeleteDnsRecords(Long userId, Long domainId, List<Long> ids) {
        userRestrictionService.assertCanOperateDns(userId);
        if (domainId == null) {
            throw BusinessException.keyed(400, "dns.domain.required");
        }
        if (ids == null || ids.isEmpty()) {
            throw BusinessException.keyed(400, "dns.record.select_required");
        }

        Subdomain subdomain = checkDomainAccess(userId, domainId);
        RootDomain rootDomain = getRootDomain(subdomain.getRootDomainId());
        checkOperationPermission(subdomain);

        List<DnsRecord> records = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, domainId)
                .eq(DnsRecord::getDeleted, 0)
                .in(DnsRecord::getId, ids));

        if (records.isEmpty()) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }

        applyPerRecord(records, record -> {
            dnsSyncService.applyDeleteRecord(subdomain, rootDomain, record);
            dnsRecordMapper.deleteById(record.getId());
        });
        dnsApiCacheService.evictDnsDataCaches();
        if (containsNsRecord(records)) {
            whoisCacheService.evictAll();
        }
    }

    /**
     * 批量逐条执行：失败交业记录错误信息，允许部分成功；全部完成后若有失败抛出聚合异常。
     */
    private void applyPerRecord(List<DnsRecord> records, java.util.function.Consumer<DnsRecord> action) {
        java.util.List<String> failures = new java.util.ArrayList<>();
        for (DnsRecord record : records) {
            try {
                action.accept(record);
            } catch (BusinessException e) {
                failures.add(record.getHostRecord() + "[" + record.getRecordType() + "]: " + e.getMessage());
            } catch (RuntimeException e) {
                failures.add(record.getHostRecord() + "[" + record.getRecordType() + "]: " + e.getMessage());
            }
        }
        if (!failures.isEmpty()) {
            throw BusinessException.keyed(500, "dns.record.batch_partial_failure", String.join("; ", failures));
        }
    }

    /**
     * 检查域名访问权限
     */
    private Subdomain checkDomainAccess(Long userId, Long domainId) {
        Subdomain subdomain = subdomainMapper.selectById(domainId);
        if (subdomain == null) {
            throw BusinessException.keyed(404, "domain.not_found");
        }
        
        if (!subdomain.getUserId().equals(userId)) {
            throw BusinessException.keyed(403, "domain.access.forbidden");
        }
        
        return subdomain;
    }

    private void enqueueContentReviewIfNeeded(Subdomain subdomain, List<DnsRecord> changedRecords) {
        if (subdomain == null) {
            return;
        }
        if (subdomain.getStatus() != DomainStatusConstants.NORMAL) {
            return;
        }
        if (changedRecords == null || changedRecords.stream().noneMatch(this::isContentReviewScannableRecord)) {
            return;
        }
        contentReviewService.enqueueTaskForDnsChange(subdomain.getId(), changedRecords);
    }

    private boolean shouldTriggerContentReviewOnUpdate(DnsRecord record, DnsRecordRequest request) {
        if (record == null || request == null) {
            return false;
        }
        if (!isContentReviewScannableType(record.getRecordType()) && !isContentReviewScannableType(request.getType())) {
            return false;
        }
        if (!StrUtil.equals(defaultText(record.getHostRecord()), defaultText(request.getName()))) {
            return true;
        }
        if (!StrUtil.equalsIgnoreCase(defaultText(record.getRecordType()), defaultText(request.getType()))) {
            return true;
        }
        if (!StrUtil.equals(defaultText(record.getRecordValue()), defaultText(request.getValue()))) {
            return true;
        }
        return !java.util.Objects.equals(record.getPriority(), request.getPriority());
    }

    private boolean isContentReviewScannableRecord(DnsRecord record) {
        return record != null && isContentReviewScannableType(record.getRecordType());
    }

    private boolean isContentReviewScannableType(String recordType) {
        String value = defaultText(recordType).toUpperCase();
        if (value.isEmpty()) {
            return false;
        }
        return !List.of("TXT", "MX", "CAA", "SRV").contains(value);
    }

    private boolean isNsRecordType(String recordType) {
        return "NS".equalsIgnoreCase(defaultText(recordType));
    }

    private boolean containsNsRecord(List<DnsRecord> records) {
        if (records == null || records.isEmpty()) {
            return false;
        }
        return records.stream().anyMatch(record -> record != null && isNsRecordType(record.getRecordType()));
    }

    private String defaultText(String value) {
        return value == null ? "" : value.trim();
    }

    /**
     * 检查操作权限 (根域名状态、子域名状态)
     */
    private void checkOperationPermission(Subdomain subdomain) {
        domainLifecycleService.assertDnsOperable(subdomain);

        // 1. 检查根域名
        RootDomain rootDomain = rootDomainMapper.selectById(subdomain.getRootDomainId());
        if (rootDomain == null) {
             throw BusinessException.keyed(500, "dns.root_domain.config_error");
        }
        
        if (rootDomain.getStatus() == 1) { // 1: 停用
            throw BusinessException.keyed(403, "dns.root_domain.disabled");
        }
        
        if (rootDomain.getAllowOperation() == 0) { // 0: 禁止操作
             throw BusinessException.keyed(403, "dns.root_domain.operation_forbidden");
        }

        // 2. 检查子域名
        // 状态：0-审核中, 1-已注册, 2-禁止操作, 3-冻结, 4-封禁, 5-已注销
        if (subdomain.getStatus() == 2) {
             throw BusinessException.keyed(403, "domain.status.operation_forbidden");
        }
        if (subdomain.getStatus() == 3) {
             throw BusinessException.keyed(403, "domain.status.frozen");
        }
        if (subdomain.getStatus() == 4) {
             throw BusinessException.keyed(403, "domain.status.banned");
        }
        if (subdomain.getStatus() == 0) {
             throw BusinessException.keyed(403, "domain.status.under_review");
        }
    }
    
    /**
     * 验证DNS记录字段
     */
    private void validateDnsRecordFields(DnsRecordRequest request, RootDomain rootDomain, Long excludeRecordId, Long subdomainId) {
        DnsRecordValidationUtil.validateAndNormalize(request, rootDomain);

        // 验证TTL
        int minTtl = rootDomain != null && rootDomain.getProviderMinTtl() != null ? rootDomain.getProviderMinTtl() : 60;
        int maxTtl = rootDomain != null && rootDomain.getProviderMaxTtl() != null ? rootDomain.getProviderMaxTtl() : 86400;
        if (request.getTtl() == null || request.getTtl() < minTtl) {
            throw BusinessException.keyed(400, "dns.record.ttl.too_small", minTtl);
        }
        if (request.getTtl() > maxTtl) {
            throw BusinessException.keyed(400, "dns.record.ttl.too_large", maxTtl);
        }
        
        // 验证线路
        if (request.getLine() == null || request.getLine().trim().isEmpty()) {
            request.setLine("default"); // 设置默认线路
        }
        if (isNsRecordType(request.getType())) {
            request.setLine("default");
        } else {
            validateRecordLine(rootDomain, request.getLine());
        }
        validateLoadBalancing(rootDomain, request, excludeRecordId, subdomainId);
        aliasRecordPolicyService.validateInternal(request, excludeRecordId, subdomainId);

        // 验证备注长度
        if (request.getRemark() != null && request.getRemark().length() > 200) {
            throw BusinessException.keyed(400, "dns.record.remark.too_long");
        }
    }

    private RootDomain getRootDomain(Long rootDomainId) {
        RootDomain rootDomain = rootDomainMapper.selectById(rootDomainId);
        if (rootDomain == null) {
            throw BusinessException.keyed(500, "dns.root_domain.config_error");
        }
        return rootDomain;
    }

    private void validateRecordLine(RootDomain rootDomain, String line) {
        if (rootDomain == null) {
            return;
        }
        if ("powerdns".equalsIgnoreCase(rootDomain.getDnsProvider())) {
            if (!powerDnsGeoLineCatalog.isValidLine(line)) {
                throw BusinessException.keyed(400, "dns.line.unsupported");
            }
            return;
        }
        if (rootDomain.getProviderCapabilitySnapshot() == null || !"tencentcloud".equalsIgnoreCase(rootDomain.getDnsProvider())) {
            return;
        }
        String snapshot = rootDomain.getProviderCapabilitySnapshot();
        String normalizedLine = normalizeTencentLineName(line);

        try {
            cn.hutool.json.JSONObject snapshotObj = cn.hutool.json.JSONUtil.parseObj(snapshot);
            cn.hutool.json.JSONArray lineOptions = snapshotObj.getJSONArray("lineOptions");
            if (lineOptions != null && !lineOptions.isEmpty()) {
                boolean found = false;
                for (int i = 0; i < lineOptions.size(); i++) {
                    cn.hutool.json.JSONObject option = lineOptions.getJSONObject(i);
                    String val = option.getStr("value");
                    if (val != null && (val.equalsIgnoreCase(line) || val.equalsIgnoreCase(normalizedLine))) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    throw BusinessException.keyed(400, "dns.line.unsupported");
                }
                return;
            }
        } catch (Exception e) {
            log.warn("Failed to parse provider capability snapshot for line validation", e);
        }

        // 默认放行 "default" 和 "默认"，防止 snapshot 为空或解析失败时阻断
        if ("default".equalsIgnoreCase(line) || "默认".equals(normalizedLine)) {
            return;
        }

        if (!snapshot.contains("\"value\":\"" + line + "\"") && !snapshot.contains("\"value\":\"" + normalizedLine + "\"") &&
            !snapshot.contains("\"value\": \"" + line + "\"") && !snapshot.contains("\"value\": \"" + normalizedLine + "\"")) {
            throw BusinessException.keyed(400, "dns.line.unsupported");
        }
    }

    private String normalizeTencentLineName(String line) {
        if (line == null || line.isBlank() || "default".equalsIgnoreCase(line)) {
            return "默认";
        }
        return switch (line.toLowerCase(Locale.ROOT)) {
            case "oversea" -> "境外";
            case "internal" -> "境内";
            case "telecom" -> "电信";
            case "unicom" -> "联通";
            case "mobile" -> "移动";
            default -> line;
        };
    }

    private void validateLoadBalancing(RootDomain rootDomain, DnsRecordRequest request, Long excludeRecordId, Long subdomainId) {
        if (request.getRecordMode() != null && request.getRecordMode() == 1) {
            long conflict = dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>()
                    .eq(DnsRecord::getSubdomainId, subdomainId)
                    .eq(DnsRecord::getHostRecord, request.getName())
                    .eq(DnsRecord::getRecordType, request.getType())
                    .eq(DnsRecord::getLine, request.getLine())
                    .eq(DnsRecord::getRecordMode, 1)
                    .eq(DnsRecord::getDeleted, 0)
                    .ne(excludeRecordId != null, DnsRecord::getId, excludeRecordId));
            if (conflict > 0) {
                throw BusinessException.keyed(400, "dns.rrset.already_exists");
            }
            return;
        }
        if (rootDomain == null || rootDomain.getProviderMaxLoadBalance() == null || rootDomain.getProviderMaxLoadBalance() <= 0) {
            return;
        }
        long sameLineCount = dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, subdomainId)
                .eq(DnsRecord::getHostRecord, request.getName())
                .eq(DnsRecord::getRecordType, request.getType())
                .eq(DnsRecord::getLine, request.getLine())
                .eq(DnsRecord::getDeleted, 0)
                .ne(excludeRecordId != null, DnsRecord::getId, excludeRecordId));
        if (sameLineCount >= rootDomain.getProviderMaxLoadBalance()) {
            throw BusinessException.keyed(400, "dns.rrset.load_balance_limit", rootDomain.getProviderMaxLoadBalance());
        }
    }
}
