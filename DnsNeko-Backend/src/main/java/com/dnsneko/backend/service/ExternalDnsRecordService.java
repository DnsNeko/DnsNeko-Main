package com.dnsneko.backend.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.constant.DomainStatusConstants;
import com.dnsneko.backend.dto.DnsRecordRequest;
import com.dnsneko.backend.dto.UpdateDnsRemarkRequest;
import com.dnsneko.backend.entity.ExternalDnsRecord;
import com.dnsneko.backend.entity.ExternalDomain;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.ExternalDnsRecordMapper;
import com.dnsneko.backend.util.DnsRecordValidationUtil;
import com.dnsneko.backend.vo.DnsRecordVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ExternalDnsRecordService {

    private final ExternalDnsRecordMapper externalDnsRecordMapper;
    private final ExternalDomainService externalDomainService;
    private final ExternalDomainSyncService externalDomainSyncService;
    private final UserRestrictionService userRestrictionService;
    private final SystemConfigService systemConfigService;
    private final ContentReviewService contentReviewService;
    private final DnsApiCacheService dnsApiCacheService;
    private final ExternalDomainCacheService externalDomainCacheService;
    private final AliasRecordPolicyService aliasRecordPolicyService;
    private final PowerDnsGeoLineCatalog powerDnsGeoLineCatalog;

    public IPage<DnsRecordVO> getDnsList(Long userId, Long domainId, Integer page, Integer size,
                                         String type, String line, Integer status, String keyword) {
        return externalDomainCacheService.getUserDnsList(
                userId, domainId, page, size, type, line, status, keyword,
                () -> loadDnsList(userId, domainId, page, size, type, line, status, keyword));
    }

    private IPage<DnsRecordVO> loadDnsList(Long userId, Long domainId, Integer page, Integer size,
                                           String type, String line, Integer status, String keyword) {
        externalDomainService.getOwnedDomain(domainId, userId);
        Page<ExternalDnsRecord> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<ExternalDnsRecord> query = buildListQuery(domainId, type, line, status, keyword);
        IPage<ExternalDnsRecord> result = externalDnsRecordMapper.selectPage(pageParam, query);
        return result.convert(this::toVo);
    }

    @Transactional(rollbackFor = Exception.class)
    public void addDnsRecord(Long userId, DnsRecordRequest request) {
        userRestrictionService.assertCanOperateDns(userId);
        ExternalDomain domain = externalDomainService.getOwnedDomain(request.getDomainId(), userId);
        checkOperationPermission(domain);
        assertRecordLimit(request.getDomainId());
        RootDomain capability = externalDomainSyncService.buildCapabilityRootDomain();
        validateFields(request, capability, null, request.getDomainId());

        ExternalDnsRecord record = buildRecordFromRequest(request);
        externalDomainSyncService.applyCreate(domain, record);
        record.setSyncStatus(1);
        externalDnsRecordMapper.insert(record);
        externalDomainSyncService.registerEAliasTaskIfNeeded(domain, record);
        dnsApiCacheService.evictDnsDataCaches();
        enqueueContentReview(domain, List.of(record));
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateDnsRecord(Long userId, Long id, DnsRecordRequest request) {
        userRestrictionService.assertCanOperateDns(userId);
        ExternalDnsRecord existing = getRecord(id);
        ExternalDomain domain = externalDomainService.getOwnedDomain(existing.getExternalDomainId(), userId);
        checkOperationPermission(domain);
        RootDomain capability = externalDomainSyncService.buildCapabilityRootDomain();
        validateFields(request, capability, id, existing.getExternalDomainId());

        ExternalDnsRecord desired = new ExternalDnsRecord();
        BeanUtil.copyProperties(existing, desired);
        applyRequestToRecord(desired, request);
        externalDomainSyncService.applyUpdate(domain, desired);
        desired.setSyncStatus(1);
        desired.setSyncError(null);
        externalDnsRecordMapper.updateById(desired);
        dnsApiCacheService.evictDnsDataCaches();
        enqueueContentReview(domain, List.of(desired));
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteDnsRecord(Long userId, Long id) {
        userRestrictionService.assertCanOperateDns(userId);
        ExternalDnsRecord record = getRecord(id);
        ExternalDomain domain = externalDomainService.getOwnedDomain(record.getExternalDomainId(), userId);
        checkOperationPermission(domain);
        externalDomainSyncService.applyDeleteRecord(domain, record);
        externalDnsRecordMapper.deleteById(id);
        dnsApiCacheService.evictDnsDataCaches();
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteDnsRecordForDomain(Long userId, Long domainId, Long id) {
        ExternalDnsRecord record = getRecord(id);
        if (!domainId.equals(record.getExternalDomainId())) {
            throw BusinessException.keyed(400, "dns.record.not_belong_to_domain");
        }
        deleteDnsRecord(userId, id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void setDnsStatus(Long userId, Long id, Integer status) {
        userRestrictionService.assertCanOperateDns(userId);
        ExternalDnsRecord existing = getRecord(id);
        ExternalDomain domain = externalDomainService.getOwnedDomain(existing.getExternalDomainId(), userId);
        checkOperationPermission(domain);
        ExternalDnsRecord desired = new ExternalDnsRecord();
        BeanUtil.copyProperties(existing, desired);
        desired.setStatus(status);
        externalDomainSyncService.applyStatus(domain, desired);
        desired.setSyncStatus(1);
        externalDnsRecordMapper.updateById(desired);
        dnsApiCacheService.evictDnsDataCaches();
    }

    public void updateDnsRemark(Long userId, Long id, UpdateDnsRemarkRequest request) {
        ExternalDnsRecord record = getRecord(id);
        externalDomainService.getOwnedDomain(record.getExternalDomainId(), userId);
        record.setRemark(request.getRemark());
        externalDnsRecordMapper.updateById(record);
        dnsApiCacheService.evictDnsDataCaches();
    }

    public void batchSetDnsStatus(Long userId, Long domainId, List<Long> ids, Integer status) {
        userRestrictionService.assertCanOperateDns(userId);
        ExternalDomain domain = externalDomainService.getOwnedDomain(domainId, userId);
        checkOperationPermission(domain);
        List<ExternalDnsRecord> records = externalDnsRecordMapper.selectList(new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, domainId)
                .eq(ExternalDnsRecord::getDeleted, 0)
                .in(ExternalDnsRecord::getId, ids));
        for (ExternalDnsRecord record : records) {
            ExternalDnsRecord desired = new ExternalDnsRecord();
            BeanUtil.copyProperties(record, desired);
            desired.setStatus(status);
            externalDomainSyncService.applyStatus(domain, desired);
            desired.setSyncStatus(1);
            externalDnsRecordMapper.updateById(desired);
        }
        dnsApiCacheService.evictDnsDataCaches();
    }

    public void batchDeleteDnsRecords(Long userId, Long domainId, List<Long> ids) {
        userRestrictionService.assertCanOperateDns(userId);
        ExternalDomain domain = externalDomainService.getOwnedDomain(domainId, userId);
        checkOperationPermission(domain);
        List<ExternalDnsRecord> records = externalDnsRecordMapper.selectList(new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, domainId)
                .eq(ExternalDnsRecord::getDeleted, 0)
                .in(ExternalDnsRecord::getId, ids));
        for (ExternalDnsRecord record : records) {
            externalDomainSyncService.applyDeleteRecord(domain, record);
            externalDnsRecordMapper.deleteById(record.getId());
        }
        dnsApiCacheService.evictDnsDataCaches();
    }

    public void batchUpdateTtl(Long userId, Long domainId, List<Long> ids, Integer ttl) {
        userRestrictionService.assertCanOperateDns(userId);
        ExternalDomain domain = externalDomainService.getOwnedDomain(domainId, userId);
        checkOperationPermission(domain);
        RootDomain capability = externalDomainSyncService.buildCapabilityRootDomain();
        int minTtl = capability.getProviderMinTtl() != null ? capability.getProviderMinTtl() : 1;
        int maxTtl = capability.getProviderMaxTtl() != null ? capability.getProviderMaxTtl() : 864000;
        if (ttl < minTtl || ttl > maxTtl) {
            throw BusinessException.keyed(400, "dns.record.ttl.range", minTtl, maxTtl);
        }
        List<ExternalDnsRecord> records = externalDnsRecordMapper.selectList(new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, domainId)
                .eq(ExternalDnsRecord::getDeleted, 0)
                .in(ExternalDnsRecord::getId, ids));
        for (ExternalDnsRecord record : records) {
            ExternalDnsRecord desired = new ExternalDnsRecord();
            BeanUtil.copyProperties(record, desired);
            desired.setTtl(ttl);
            externalDomainSyncService.applyUpdate(domain, desired);
            desired.setSyncStatus(1);
            externalDnsRecordMapper.updateById(desired);
        }
        dnsApiCacheService.evictDnsDataCaches();
    }

    public void batchUpdateLine(Long userId, Long domainId, List<Long> ids, String line) {
        userRestrictionService.assertCanOperateDns(userId);
        ExternalDomain domain = externalDomainService.getOwnedDomain(domainId, userId);
        checkOperationPermission(domain);
        if (line == null || line.trim().isEmpty()) {
            throw BusinessException.keyed(400, "dns.line.required");
        }
        if (!powerDnsGeoLineCatalog.isValidLine(line.trim())) {
            throw BusinessException.keyed(400, "dns.line.unsupported");
        }
        List<ExternalDnsRecord> records = externalDnsRecordMapper.selectList(new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, domainId)
                .eq(ExternalDnsRecord::getDeleted, 0)
                .in(ExternalDnsRecord::getId, ids));
        if (records.isEmpty()) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }
        final String finalLine = line.trim();
        applyPerRecord(records, record -> {
            if ("NS".equalsIgnoreCase(record.getRecordType())) {
                throw BusinessException.keyed(400, "dns.record.ns_line_change_unsupported");
            }
            ExternalDnsRecord desired = new ExternalDnsRecord();
            BeanUtil.copyProperties(record, desired);
            desired.setLine(finalLine);
            externalDomainSyncService.applyUpdate(domain, desired);
            desired.setSyncStatus(1);
            desired.setSyncError(null);
            externalDnsRecordMapper.updateById(desired);
        });
        dnsApiCacheService.evictDnsDataCaches();
    }

    private ExternalDnsRecord getRecord(Long id) {
        ExternalDnsRecord record = externalDnsRecordMapper.selectById(id);
        if (record == null || record.getDeleted() == 1) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }
        return record;
    }

    private void checkOperationPermission(ExternalDomain domain) {
        if (domain.getStatus() == DomainStatusConstants.FORBIDDEN) {
            throw BusinessException.keyed(403, "domain.status.operation_forbidden");
        }
        if (domain.getStatus() == DomainStatusConstants.FROZEN) {
            throw BusinessException.keyed(403, "domain.status.frozen");
        }
        if (domain.getStatus() == DomainStatusConstants.BANNED) {
            throw BusinessException.keyed(403, "domain.status.banned");
        }
        if (domain.getStatus() != DomainStatusConstants.NORMAL) {
            throw BusinessException.keyed(403, "domain.status.operation_unavailable");
        }
    }

    private void assertRecordLimit(Long domainId) {
        int limit = systemConfigService.getIntConfigValue("external_domain_dns_record_limit", 100);
        long count = externalDnsRecordMapper.selectCount(new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, domainId)
                .eq(ExternalDnsRecord::getDeleted, 0));
        if (count >= limit) {
            throw BusinessException.keyed(400, "dns.record.limit_reached", limit);
        }
    }

    private void validateFields(DnsRecordRequest request, RootDomain rootDomain, Long excludeId, Long domainId) {
        DnsRecordValidationUtil.validateAndNormalize(request, rootDomain);
        int minTtl = rootDomain.getProviderMinTtl() != null ? rootDomain.getProviderMinTtl() : 1;
        int maxTtl = rootDomain.getProviderMaxTtl() != null ? rootDomain.getProviderMaxTtl() : 864000;
        if (request.getTtl() == null || request.getTtl() < minTtl || request.getTtl() > maxTtl) {
            throw BusinessException.keyed(400, "dns.record.ttl.range", minTtl, maxTtl);
        }
        if (request.getLine() == null || request.getLine().isBlank()) {
            request.setLine("default");
        }
        if ("NS".equalsIgnoreCase(request.getType())) {
            request.setLine("default");
        } else if ("powerdns".equalsIgnoreCase(rootDomain.getDnsProvider())
                && !powerDnsGeoLineCatalog.isValidLine(request.getLine())) {
            throw BusinessException.keyed(400, "dns.line.unsupported");
        }
        validateLoadBalancing(rootDomain, request, excludeId, domainId);
        aliasRecordPolicyService.validateExternal(request, excludeId, domainId);
    }

    private void validateLoadBalancing(RootDomain rootDomain, DnsRecordRequest request, Long excludeId, Long domainId) {
        if (request.getRecordMode() != null && request.getRecordMode() == 1) {
            long conflict = externalDnsRecordMapper.selectCount(new LambdaQueryWrapper<ExternalDnsRecord>()
                    .eq(ExternalDnsRecord::getExternalDomainId, domainId)
                    .eq(ExternalDnsRecord::getHostRecord, request.getName())
                    .eq(ExternalDnsRecord::getRecordType, request.getType())
                    .eq(ExternalDnsRecord::getLine, request.getLine())
                    .eq(ExternalDnsRecord::getRecordMode, 1)
                    .eq(ExternalDnsRecord::getDeleted, 0)
                    .ne(excludeId != null, ExternalDnsRecord::getId, excludeId));
            if (conflict > 0) {
                throw BusinessException.keyed(400, "dns.rrset.already_exists");
            }
            return;
        }
        if (rootDomain == null || rootDomain.getProviderMaxLoadBalance() == null || rootDomain.getProviderMaxLoadBalance() <= 0) {
            return;
        }
        long sameLineCount = externalDnsRecordMapper.selectCount(new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, domainId)
                .eq(ExternalDnsRecord::getHostRecord, request.getName())
                .eq(ExternalDnsRecord::getRecordType, request.getType())
                .eq(ExternalDnsRecord::getLine, request.getLine())
                .eq(ExternalDnsRecord::getDeleted, 0)
                .ne(excludeId != null, ExternalDnsRecord::getId, excludeId));
        if (sameLineCount >= rootDomain.getProviderMaxLoadBalance()) {
            throw BusinessException.keyed(400, "dns.rrset.load_balance_limit", rootDomain.getProviderMaxLoadBalance());
        }
    }

    private void applyPerRecord(List<ExternalDnsRecord> records, java.util.function.Consumer<ExternalDnsRecord> action) {
        java.util.List<String> failures = new java.util.ArrayList<>();
        for (ExternalDnsRecord record : records) {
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

    private ExternalDnsRecord buildRecordFromRequest(DnsRecordRequest request) {
        ExternalDnsRecord record = new ExternalDnsRecord();
        record.setExternalDomainId(request.getDomainId());
        applyRequestToRecord(record, request);
        record.setStatus(1);
        record.setDeleted(0);
        return record;
    }

    private void applyRequestToRecord(ExternalDnsRecord record, DnsRecordRequest request) {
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
    }

    private LambdaQueryWrapper<ExternalDnsRecord> buildListQuery(Long domainId, String type, String line,
                                                                 Integer status, String keyword) {
        LambdaQueryWrapper<ExternalDnsRecord> query = new LambdaQueryWrapper<>();
        query.eq(ExternalDnsRecord::getExternalDomainId, domainId);
        query.eq(ExternalDnsRecord::getDeleted, 0);
        if (type != null && !type.isEmpty()) {
            query.eq(ExternalDnsRecord::getRecordType, type);
        }
        if (line != null && !line.isEmpty()) {
            query.eq(ExternalDnsRecord::getLine, line);
        }
        if (status != null) {
            query.eq(ExternalDnsRecord::getStatus, status);
        }
        if (keyword != null && !keyword.isEmpty()) {
            query.and(w -> w.like(ExternalDnsRecord::getHostRecord, keyword)
                    .or().like(ExternalDnsRecord::getRecordValue, keyword));
        }
        query.orderByDesc(ExternalDnsRecord::getId);
        return query;
    }

    private DnsRecordVO toVo(ExternalDnsRecord item) {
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
    }

    private void enqueueContentReview(ExternalDomain domain, List<ExternalDnsRecord> records) {
        if (!systemConfigService.isExternalDomainContentReviewEnabled()) {
            return;
        }
        if (domain.getStatus() != DomainStatusConstants.NORMAL) {
            return;
        }
        contentReviewService.enqueueTaskForExternalDnsChange(domain.getId(), records);
    }
}
