package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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
import cn.hutool.core.bean.BeanUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * 后台DNS记录服务类 (无权限限制)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminDnsService {

    private final DnsRecordMapper dnsRecordMapper;
    private final SubdomainMapper subdomainMapper;
    private final RootDomainMapper rootDomainMapper;
    private final DnsSyncService dnsSyncService;
    private final WhoisCacheService whoisCacheService;
    private final AliasRecordPolicyService aliasRecordPolicyService;
    private final PowerDnsGeoLineCatalog powerDnsGeoLineCatalog;

    /**
     * 获取DNS记录列表
     */
    public IPage<DnsRecordVO> getDnsList(Long domainId, Integer page, Integer size, String type, String line, Integer status, String keyword) {
        // 检查域名是否存在
        Subdomain subdomain = subdomainMapper.selectById(domainId);
        if (subdomain == null) {
            throw BusinessException.keyed(404, "domain.not_found");
        }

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
            BeanUtils.copyProperties(item, vo);
            vo.setName(item.getHostRecord());
            vo.setType(item.getRecordType());
            vo.setValue(item.getRecordValue());
            vo.setRecordSet(item.getRecordMode() != null && item.getRecordMode() == 1);
            vo.setLoadBalance(item.getLoadBalance());
            vo.setHealthCheckEnabled(item.getHealthCheckEnabled() != null && item.getHealthCheckEnabled() == 1);
            vo.setHealthCheckPort(item.getHealthCheckPort());
            vo.setUpdateTime(item.getUpdatedAt());
            return vo;
        });
    }

    /**
     * 添加DNS记录（上游优先）
     */
    public void addDnsRecord(DnsRecordRequest request) {
        Subdomain subdomain = subdomainMapper.selectById(request.getDomainId());
        if (subdomain == null) {
            throw BusinessException.keyed(404, "domain.not_found");
        }

        RootDomain rootDomain = getRootDomain(subdomain.getRootDomainId());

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
        record.setStatus(1);
        record.setDeleted(0);

        String upstreamId = dnsSyncService.applyCreate(subdomain, rootDomain, record);
        record.setUpstreamRecordId(upstreamId);
        record.setSyncStatus(1);
        try {
            dnsRecordMapper.insert(record);
            dnsSyncService.registerEAliasTaskIfNeeded(subdomain, rootDomain, record);
        } catch (RuntimeException localErr) {
            log.error("后台：本地保存DNS记录失败，尝试回滚上游 upstreamId={} subdomainId={}", upstreamId, subdomain.getId(), localErr);
            try {
                dnsSyncService.applyDelete(subdomain, rootDomain, upstreamId);
            } catch (Exception rollbackErr) {
                log.error("后台：回滚上游失败，残留孤儿记录 upstreamId={} subdomainId={}", upstreamId, subdomain.getId(), rollbackErr);
            }
            throw BusinessException.keyed(500, "dns.record.save_failed", localErr.getMessage());
        }
        if (isNsRecordType(record.getRecordType())) {
            whoisCacheService.evictAll();
        }
    }

    /**
     * 修改DNS记录（上游优先）
     */
    public void updateDnsRecord(Long id, DnsRecordRequest request) {
        DnsRecord existing = dnsRecordMapper.selectById(id);
        if (existing == null || existing.getDeleted() == 1) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }

        Subdomain subdomain = subdomainMapper.selectById(existing.getSubdomainId());
        if (subdomain == null) {
            throw BusinessException.keyed(404, "domain.not_found");
        }

        RootDomain rootDomain = getRootDomain(subdomain.getRootDomainId());
        validateDnsRecordFields(request, rootDomain, id, existing.getSubdomainId());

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

        dnsSyncService.applyUpdate(subdomain, rootDomain, desired);
        desired.setSyncStatus(1);
        desired.setSyncError(null);
        try {
            dnsRecordMapper.updateById(desired);
        } catch (RuntimeException localErr) {
            log.error("后台：本地更新DNS记录失败，尝试回滚上游到原值 recordId={}", existing.getId(), localErr);
            try {
                dnsSyncService.applyUpdate(subdomain, rootDomain, existing);
            } catch (Exception rollbackErr) {
                log.error("后台：回滚上游失败，上下游不一致 recordId={}", existing.getId(), rollbackErr);
            }
            throw BusinessException.keyed(500, "dns.record.save_failed", localErr.getMessage());
        }
        if (isNsRecordType(existing.getRecordType()) || isNsRecordType(desired.getRecordType())) {
            whoisCacheService.evictAll();
        }
    }

    /**
     * 仅更新DNS记录备注（不调用上游DNS服务商）
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateDnsRemark(Long id, UpdateDnsRemarkRequest request) {
        DnsRecord record = dnsRecordMapper.selectById(id);
        if (record == null || record.getDeleted() == 1) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }
        
        // 仅更新备注字段
        record.setRemark(request.getRemark());
        dnsRecordMapper.updateById(record);
    }

    /**
     * 删除DNS记录（上游优先）
     */
    public void deleteDnsRecord(Long id) {
        DnsRecord record = dnsRecordMapper.selectById(id);
        if (record == null || record.getDeleted() == 1) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }

        Subdomain subdomain = subdomainMapper.selectById(record.getSubdomainId());
        if (subdomain == null) {
            throw BusinessException.keyed(404, "domain.not_found");
        }
        RootDomain rootDomain = getRootDomain(subdomain.getRootDomainId());

        dnsSyncService.applyDeleteRecord(subdomain, rootDomain, record);
        dnsRecordMapper.deleteById(id);
        if (isNsRecordType(record.getRecordType())) {
            whoisCacheService.evictAll();
        }
    }

    /**
     * 设置DNS记录状态（上游优先）
     */
    public void setDnsStatus(Long id, Integer status) {
        DnsRecord existing = dnsRecordMapper.selectById(id);
        if (existing == null || existing.getDeleted() == 1) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }

        Subdomain subdomain = subdomainMapper.selectById(existing.getSubdomainId());
        if (subdomain == null) {
            throw BusinessException.keyed(404, "domain.not_found");
        }
        RootDomain rootDomain = getRootDomain(subdomain.getRootDomainId());

        DnsRecord desired = new DnsRecord();
        BeanUtil.copyProperties(existing, desired);
        desired.setStatus(status);

        dnsSyncService.applyStatus(subdomain, rootDomain, desired);
        desired.setSyncStatus(1);
        desired.setSyncError(null);
        dnsRecordMapper.updateById(desired);
        if (isNsRecordType(existing.getRecordType())) {
            whoisCacheService.evictAll();
        }
    }

    /**
     * 批量设置DNS记录状态（上游优先）
     */
    public void batchSetDnsStatus(Long domainId, List<Long> ids, Integer status) {
        if (domainId == null) {
            throw BusinessException.keyed(400, "dns.domain.required");
        }
        if (ids == null || ids.isEmpty()) {
            throw BusinessException.keyed(400, "dns.record.select_required");
        }
        Subdomain subdomain = subdomainMapper.selectById(domainId);
        if (subdomain == null) {
            throw BusinessException.keyed(404, "domain.not_found");
        }
        RootDomain rootDomain = getRootDomain(subdomain.getRootDomainId());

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
        if (containsNsRecord(records)) {
            whoisCacheService.evictAll();
        }
    }

    /**
     * 批量修改TTL（上游优先）
     */
    public void batchUpdateTtl(Long domainId, List<Long> ids, Integer ttl) {
        if (domainId == null) {
            throw BusinessException.keyed(400, "dns.domain.required");
        }
        if (ids == null || ids.isEmpty()) {
            throw BusinessException.keyed(400, "dns.record.select_required");
        }
        if (ttl == null || ttl <= 0) {
            throw BusinessException.keyed(400, "dns.record.ttl.required");
        }
        Subdomain subdomain = subdomainMapper.selectById(domainId);
        if (subdomain == null) {
            throw BusinessException.keyed(404, "domain.not_found");
        }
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
    }

    /**
     * 批量修改解析线路（上游优先）
     */
    public void batchUpdateLine(Long domainId, List<Long> ids, String line) {
        if (domainId == null) {
            throw BusinessException.keyed(400, "dns.domain.required");
        }
        if (ids == null || ids.isEmpty()) {
            throw BusinessException.keyed(400, "dns.record.select_required");
        }
        if (line == null || line.trim().isEmpty()) {
            throw BusinessException.keyed(400, "dns.line.required");
        }
        Subdomain subdomain = subdomainMapper.selectById(domainId);
        if (subdomain == null) {
            throw BusinessException.keyed(404, "domain.not_found");
        }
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
    }

    /**
     * 批量删除DNS记录（上游优先）
     */
    public void batchDeleteDnsRecords(Long domainId, List<Long> ids) {
        if (domainId == null) {
            throw BusinessException.keyed(400, "dns.domain.required");
        }
        if (ids == null || ids.isEmpty()) {
            throw BusinessException.keyed(400, "dns.record.select_required");
        }
        Subdomain subdomain = subdomainMapper.selectById(domainId);
        if (subdomain == null) {
            throw BusinessException.keyed(404, "domain.not_found");
        }

        List<DnsRecord> records = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, domainId)
                .eq(DnsRecord::getDeleted, 0)
                .in(DnsRecord::getId, ids));
        if (records.isEmpty()) {
            throw BusinessException.keyed(404, "dns.record.not_found");
        }

        RootDomain rootDomain = getRootDomain(subdomain.getRootDomainId());
        applyPerRecord(records, record -> {
            dnsSyncService.applyDeleteRecord(subdomain, rootDomain, record);
            dnsRecordMapper.deleteById(record.getId());
        });
        if (containsNsRecord(records)) {
            whoisCacheService.evictAll();
        }
    }

    private void applyPerRecord(List<DnsRecord> records, Consumer<DnsRecord> action) {
        List<String> failures = new ArrayList<>();
        for (DnsRecord record : records) {
            try {
                action.accept(record);
            } catch (RuntimeException e) {
                failures.add(record.getHostRecord() + "[" + record.getRecordType() + "]: " + e.getMessage());
            }
        }
        if (!failures.isEmpty()) {
            throw BusinessException.keyed(500, "dns.record.batch_partial_failure", String.join("; ", failures));
        }
    }

    private void validateDnsRecordFields(DnsRecordRequest request, RootDomain rootDomain, Long excludeRecordId, Long subdomainId) {
        DnsRecordValidationUtil.validateAndNormalize(request, rootDomain);

        int minTtl = rootDomain != null && rootDomain.getProviderMinTtl() != null ? rootDomain.getProviderMinTtl() : 60;
        int maxTtl = rootDomain != null && rootDomain.getProviderMaxTtl() != null ? rootDomain.getProviderMaxTtl() : 86400;
        if (request.getTtl() == null || request.getTtl() < minTtl) {
            throw BusinessException.keyed(400, "dns.record.ttl.too_small", minTtl);
        }
        if (request.getTtl() > maxTtl) {
            throw BusinessException.keyed(400, "dns.record.ttl.too_large", maxTtl);
        }
        if (request.getLine() == null || request.getLine().trim().isEmpty()) {
            request.setLine("default");
        }
        if (isNsRecordType(request.getType())) {
            request.setLine("default");
        } else {
            validateRecordLine(rootDomain, request.getLine());
        }
        validateLoadBalancing(rootDomain, request, excludeRecordId, subdomainId);
        aliasRecordPolicyService.validateInternal(request, excludeRecordId, subdomainId);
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

    private boolean isNsRecordType(String recordType) {
        return recordType != null && "NS".equalsIgnoreCase(recordType.trim());
    }

    private boolean containsNsRecord(List<DnsRecord> records) {
        if (records == null || records.isEmpty()) {
            return false;
        }
        return records.stream().anyMatch(record -> record != null && isNsRecordType(record.getRecordType()));
    }
}
