package com.dnsneko.backend.service;

import com.dnsneko.backend.constant.DomainStatusConstants;
import com.dnsneko.backend.constant.ExternalDomainNsStatusConstants;
import com.dnsneko.backend.entity.DnsProviderAccount;
import com.dnsneko.backend.entity.ExternalDnsRecord;
import com.dnsneko.backend.entity.ExternalDomain;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.DnsProviderAccountMapper;
import com.dnsneko.backend.mapper.ExternalDnsRecordMapper;
import com.dnsneko.backend.util.EAliasUtil;
import com.dnsneko.backend.util.PowerDnsLuaUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalDomainSyncService {

    private final DnsProviderAccountMapper dnsProviderAccountMapper;
    private final ExternalDnsRecordMapper externalDnsRecordMapper;
    private final PowerDnsService powerDnsService;
    private final EAliasSyncService eAliasSyncService;
    private final SystemConfigService systemConfigService;
    private final PowerDnsGeoRoutingService powerDnsGeoRoutingService;
    private final PowerDnsGeoLineCatalog powerDnsGeoLineCatalog;

    private final ConcurrentHashMap<Long, ReentrantLock> domainLocks = new ConcurrentHashMap<>();

    public void applyCreate(ExternalDomain domain, ExternalDnsRecord record) {
        validateOperable(domain);
        DnsProviderAccount account = loadUpstreamAccount();
        withDomainLock(domain.getId(), () -> {
            try {
                String rr = buildRr(record);
                String upstreamId = addRecord(account, domain.getDomain(), rr, record);
                record.setUpstreamRecordId(upstreamId);
                applyUpstreamStatus(account, domain.getDomain(), record);
            } catch (BusinessException e) {
                throw e;
            } catch (Exception e) {
                throw new BusinessException(500, "同步解析记录失败: " + e.getMessage());
            }
        });
    }

    public void applyUpdate(ExternalDomain domain, ExternalDnsRecord record) {
        validateOperable(domain);
        DnsProviderAccount account = loadUpstreamAccount();
        withDomainLock(domain.getId(), () -> {
            try {
                String rr = buildRr(record);
                if (record.getUpstreamRecordId() == null || record.getUpstreamRecordId().isBlank()) {
                    String upstreamId = addRecord(account, domain.getDomain(), rr, record);
                    record.setUpstreamRecordId(upstreamId);
                } else {
                    updateRecord(account, domain.getDomain(), record.getUpstreamRecordId(), rr, record);
                }
                applyUpstreamStatus(account, domain.getDomain(), record);
            } catch (BusinessException e) {
                throw e;
            } catch (Exception e) {
                throw new BusinessException(500, "同步解析记录失败: " + e.getMessage());
            }
        });
    }

    public void applyDelete(ExternalDomain domain, String upstreamRecordId) {
        applyDelete(domain, upstreamRecordId, null);
    }

    public void applyDelete(ExternalDomain domain, String upstreamRecordId, ExternalDnsRecord record) {
        if (upstreamRecordId == null || upstreamRecordId.isBlank()) {
            if (record != null && EAliasUtil.isEAliasType(record.getRecordType()) && record.getId() != null) {
                DnsProviderAccount account = loadUpstreamAccount();
                try {
                    eAliasSyncService.applyDelete(account, domain.getDomain(), null,
                            EAliasSyncService.DOMAIN_TYPE_EXTERNAL, record.getId());
                } catch (Exception e) {
                    log.warn("applyDelete E-ALIAS task cleanup failed for record {}: {}", record.getId(), e.getMessage());
                }
            }
            return;
        }
        DnsProviderAccount account = loadUpstreamAccount();
        withDomainLock(domain.getId(), () -> {
            try {
                deleteRecord(account, domain.getDomain(), upstreamRecordId, record);
            } catch (Exception e) {
                String msg = e.getMessage();
                if (msg != null && msg.contains("not exist")) {
                    return;
                }
                throw new BusinessException(500, "删除解析记录失败: " + msg);
            }
        });
    }

    public void applyDeleteRecord(ExternalDomain domain, ExternalDnsRecord record) {
        if (record == null) {
            return;
        }
        applyDelete(domain, record.getUpstreamRecordId(), record);
    }

    public void applyStatus(ExternalDomain domain, ExternalDnsRecord record) {
        validateOperable(domain);
        if (record.getUpstreamRecordId() == null || record.getUpstreamRecordId().isBlank()) {
            applyUpdate(domain, record);
            return;
        }
        DnsProviderAccount account = loadUpstreamAccount();
        withDomainLock(domain.getId(), () -> {
            try {
                applyUpstreamStatus(account, domain.getDomain(), record);
            } catch (Exception e) {
                throw new BusinessException(500, "设置解析状态失败: " + e.getMessage());
            }
        });
    }

    public void suspendResolution(ExternalDomain domain) {
        withDomainLock(domain.getId(), () -> {
            List<ExternalDnsRecord> records = externalDnsRecordMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ExternalDnsRecord>()
                            .eq(ExternalDnsRecord::getExternalDomainId, domain.getId())
                            .eq(ExternalDnsRecord::getDeleted, 0));
            for (ExternalDnsRecord record : records) {
                if (record.getUpstreamRecordId() == null || record.getUpstreamRecordId().isBlank()) {
                    continue;
                }
                try {
                    applyDelete(domain, record.getUpstreamRecordId(), record);
                    record.setUpstreamRecordId(null);
                    record.setSyncStatus(0);
                    record.setSyncError(null);
                    externalDnsRecordMapper.updateById(record);
                } catch (Exception e) {
                    log.error("suspend external domain {} record {}: {}", domain.getDomain(), record.getId(), e.getMessage());
                    String errorMessage = e.getMessage();
                    if (errorMessage != null && errorMessage.contains("not exist")) {
                        record.setUpstreamRecordId(null);
                        record.setSyncStatus(0);
                        externalDnsRecordMapper.updateById(record);
                    }
                }
            }
        });
    }

    public void restoreResolution(ExternalDomain domain) {
        if (domain.getStatus() != null
                && domain.getStatus() != DomainStatusConstants.NORMAL
                && domain.getStatus() != DomainStatusConstants.FORBIDDEN) {
            return;
        }
        if (domain.getNsStatus() == null || domain.getNsStatus() != ExternalDomainNsStatusConstants.NORMAL) {
            return;
        }
        withDomainLock(domain.getId(), () -> {
            List<ExternalDnsRecord> records = externalDnsRecordMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ExternalDnsRecord>()
                            .eq(ExternalDnsRecord::getExternalDomainId, domain.getId())
                            .eq(ExternalDnsRecord::getDeleted, 0));
            for (ExternalDnsRecord record : records) {
                boolean hasUpstream = record.getUpstreamRecordId() != null && !record.getUpstreamRecordId().isBlank();
                boolean synced = record.getSyncStatus() != null && record.getSyncStatus() == 1;
                if (hasUpstream && synced) {
                    continue;
                }
                try {
                    ExternalDnsRecord desired = copyRecord(record);
                    applyUpdateUnchecked(domain, desired);
                    desired.setSyncStatus(1);
                    desired.setSyncError(null);
                    externalDnsRecordMapper.updateById(desired);
                } catch (Exception e) {
                    log.error("restore external domain {} record {}: {}", domain.getDomain(), record.getId(), e.getMessage());
                }
            }
        });
    }

    public void applyCreateUnchecked(ExternalDomain domain, ExternalDnsRecord record) {
        DnsProviderAccount account = loadUpstreamAccount();
        withDomainLock(domain.getId(), () -> {
            try {
                String rr = buildRr(record);
                String upstreamId = addRecord(account, domain.getDomain(), rr, record);
                record.setUpstreamRecordId(upstreamId);
                applyUpstreamStatus(account, domain.getDomain(), record);
            } catch (BusinessException e) {
                throw e;
            } catch (Exception e) {
                throw new BusinessException(500, "同步解析记录失败: " + e.getMessage());
            }
        });
    }

    public void applyUpdateUnchecked(ExternalDomain domain, ExternalDnsRecord record) {
        DnsProviderAccount account = loadUpstreamAccount();
        withDomainLock(domain.getId(), () -> {
            try {
                String rr = buildRr(record);
                if (record.getUpstreamRecordId() == null || record.getUpstreamRecordId().isBlank()) {
                    String upstreamId = addRecord(account, domain.getDomain(), rr, record);
                    record.setUpstreamRecordId(upstreamId);
                } else {
                    updateRecord(account, domain.getDomain(), record.getUpstreamRecordId(), rr, record);
                }
                applyUpstreamStatus(account, domain.getDomain(), record);
            } catch (BusinessException e) {
                throw e;
            } catch (Exception e) {
                throw new BusinessException(500, "同步解析记录失败: " + e.getMessage());
            }
        });
    }

    public void applyStatusUnchecked(ExternalDomain domain, ExternalDnsRecord record) {
        if (record.getUpstreamRecordId() == null || record.getUpstreamRecordId().isBlank()) {
            applyUpdateUnchecked(domain, record);
            return;
        }
        DnsProviderAccount account = loadUpstreamAccount();
        withDomainLock(domain.getId(), () -> {
            try {
                applyUpstreamStatus(account, domain.getDomain(), record);
            } catch (Exception e) {
                throw new BusinessException(500, "设置解析状态失败: " + e.getMessage());
            }
        });
    }

    private ExternalDnsRecord copyRecord(ExternalDnsRecord source) {
        ExternalDnsRecord copy = new ExternalDnsRecord();
        copy.setId(source.getId());
        copy.setExternalDomainId(source.getExternalDomainId());
        copy.setRecordType(source.getRecordType());
        copy.setRecordMode(source.getRecordMode());
        copy.setLoadBalance(source.getLoadBalance());
        copy.setHealthCheckEnabled(source.getHealthCheckEnabled());
        copy.setHealthCheckPort(source.getHealthCheckPort());
        copy.setHostRecord(source.getHostRecord());
        copy.setRecordValue(source.getRecordValue());
        copy.setLine(source.getLine());
        copy.setTtl(source.getTtl());
        copy.setPriority(source.getPriority());
        copy.setRemark(source.getRemark());
        copy.setUpstreamRecordId(source.getUpstreamRecordId());
        copy.setStatus(source.getStatus());
        copy.setDeleted(source.getDeleted());
        copy.setSyncStatus(source.getSyncStatus());
        copy.setSyncError(source.getSyncError());
        return copy;
    }

    public void ensureZoneSoaAndNsEnabled(ExternalDomain domain) {
        ensureZoneSoaAndNs(domain);
    }

    public void disableZoneSoaAndRootNs(ExternalDomain domain) {
        DnsProviderAccount account = loadUpstreamAccount();
        try {
            powerDnsService.setZoneSoaAndRootNsEnabled(account.getAccessKey(), account.getSecretKey(), domain.getDomain(), false);
        } catch (Exception e) {
            log.warn("disable SOA/NS for {} failed: {}", domain.getDomain(), e.getMessage());
        }
    }

    public void enableZoneSoaAndRootNs(ExternalDomain domain) {
        DnsProviderAccount account = loadUpstreamAccount();
        try {
            if (!hasSoaAndNs(domain)) {
                ensureZoneSoaAndNs(domain);
                return;
            }
            powerDnsService.setZoneSoaAndRootNsEnabled(account.getAccessKey(), account.getSecretKey(), domain.getDomain(), true);
        } catch (Exception e) {
            log.warn("enable SOA/NS for {} failed, trying recreate: {}", domain.getDomain(), e.getMessage());
            ensureZoneSoaAndNs(domain);
        }
    }

    public void ensureZoneSoaAndNs(ExternalDomain domain) {
        DnsProviderAccount account = loadUpstreamAccount();
        try {
            powerDnsService.ensureZoneSoaAndNs(
                    account.getAccessKey(),
                    account.getSecretKey(),
                    domain.getDomain(),
                    systemConfigService.getExternalDomainNsServers(),
                    systemConfigService.getExternalDomainSoaAdminEmail(),
                    systemConfigService.getIntConfigValue("external_domain_soa_ttl", 3600),
                    systemConfigService.getIntConfigValue("external_domain_soa_refresh", 10800),
                    systemConfigService.getIntConfigValue("external_domain_soa_retry", 3600),
                    systemConfigService.getIntConfigValue("external_domain_soa_expire", 604800),
                    systemConfigService.getIntConfigValue("external_domain_soa_minimum", 3600)
            );
        } catch (Exception e) {
            throw new BusinessException(500, "创建上游域名失败: " + e.getMessage());
        }
    }

    public void deleteZoneSoaAndRootNs(ExternalDomain domain) {
        disableZoneSoaAndRootNs(domain);
    }

    public boolean hasSoaAndNs(ExternalDomain domain) {
        DnsProviderAccount account = loadUpstreamAccount();
        try {
            return powerDnsService.hasSoaAndNsRecords(account.getAccessKey(), account.getSecretKey(), domain.getDomain());
        } catch (Exception e) {
            return false;
        }
    }

    private void setRecordEnabled(DnsProviderAccount account, ExternalDomain domain, ExternalDnsRecord record, boolean enabled) throws Exception {
        powerDnsService.setDomainRecordStatus(account.getAccessKey(), account.getSecretKey(),
                domain.getDomain(), record.getUpstreamRecordId(), enabled);
    }

    public void deleteUpstreamZone(ExternalDomain domain) {
        DnsProviderAccount account = loadUpstreamAccount();
        try {
            powerDnsService.deleteZone(account.getAccessKey(), account.getSecretKey(), domain.getDomain());
        } catch (Exception e) {
            log.warn("delete zone {} failed: {}", domain.getDomain(), e.getMessage());
        }
    }

    public boolean shouldKeepUpstream(ExternalDomain domain) {
        if (domain.getNsStatus() == null || domain.getNsStatus() != ExternalDomainNsStatusConstants.NORMAL) {
            return true;
        }
        if (domain.getStatus() == null) {
            return true;
        }
        return domain.getStatus() != DomainStatusConstants.NORMAL
                && domain.getStatus() != DomainStatusConstants.FORBIDDEN;
    }

    public DnsProviderAccount loadUpstreamAccount() {
        Long accountId = systemConfigService.getExternalDomainUpstreamAccountId();
        if (accountId == null) {
            throw new BusinessException(500, "外部域名上游账号未配置");
        }
        DnsProviderAccount account = dnsProviderAccountMapper.selectById(accountId);
        if (account == null || !"powerdns".equalsIgnoreCase(account.getProvider())) {
            throw new BusinessException(500, "外部域名上游账号配置异常");
        }
        return account;
    }

    public static String buildPowerDnsCapabilitySnapshot(PowerDnsGeoLineCatalog catalog) {
        cn.hutool.json.JSONObject snapshot = new cn.hutool.json.JSONObject();
        cn.hutool.json.JSONArray lineOptions = new cn.hutool.json.JSONArray();
        for (com.dnsneko.backend.vo.GeoLineOptionVO option : catalog.buildCapabilityLineOptions()) {
            cn.hutool.json.JSONObject item = new cn.hutool.json.JSONObject();
            item.set("label", option.getLabelZh());
            item.set("value", option.getValue());
            item.set("category", option.getCategory());
            item.set("available", option.getAvailable());
            lineOptions.add(item);
        }
        snapshot.set("lineOptions", lineOptions);
        return snapshot.toString();
    }

    public RootDomain buildCapabilityRootDomain() {
        RootDomain root = new RootDomain();
        root.setDnsProvider("powerdns");
        root.setProviderCapabilitySnapshot(buildPowerDnsCapabilitySnapshot(powerDnsGeoLineCatalog));
        root.setProviderMinTtl(1);
        root.setProviderMaxTtl(864000);
        root.setProviderMaxLoadBalance(100);
        root.setProviderMaxSubdomainLevel(100);
        root.setProviderDefaultTtl(600);
        root.setAllowOperation(1);
        root.setStatus(0);
        return root;
    }

    private void validateOperable(ExternalDomain domain) {
        if (isDomainStatusBlockingSync(domain)) {
            throw new BusinessException(403, "当前域名状态不允许同步解析");
        }
    }

    private boolean isDomainStatusBlockingSync(ExternalDomain domain) {
        if (domain.getStatus() == null) {
            return true;
        }
        return domain.getStatus() != DomainStatusConstants.NORMAL
                && domain.getStatus() != DomainStatusConstants.FORBIDDEN;
    }

    public void registerEAliasTaskIfNeeded(ExternalDomain domain, ExternalDnsRecord record) {
        if (!EAliasUtil.isEAliasType(record.getRecordType()) || record.getId() == null) {
            return;
        }
        DnsProviderAccount account = loadUpstreamAccount();
        eAliasSyncService.registerExternalTask(account, domain, record, buildRr(record));
    }

    private String buildRr(ExternalDnsRecord record) {
        return "@".equals(record.getHostRecord()) ? "@" : record.getHostRecord();
    }

    private String addRecord(DnsProviderAccount account, String zone, String rr, ExternalDnsRecord record) throws Exception {
        if (EAliasUtil.isEAliasType(record.getRecordType())) {
            return eAliasSyncService.applyCreateExternal(account, newExternalDomain(zone), record, rr);
        }
        if (powerDnsGeoRoutingService.supportsGeoRoutingRecord(record.getRecordType())) {
            PowerDnsGeoRoutingService.GeoSyncResult result = powerDnsGeoRoutingService.syncExternalGroup(
                    account.getAccessKey(), account.getSecretKey(), zone, rr,
                    record.getExternalDomainId(), record.getHostRecord(), record.getRecordType(),
                    record, null, null, null);
            powerDnsGeoRoutingService.updateExternalSiblingUpstreamIds(
                    record.getExternalDomainId(), record.getHostRecord(), record.getRecordType(),
                    result.upstreamId(), null);
            return result.upstreamId();
        }
        if (isRecordSet(record)) {
            return powerDnsService.addDomainRecordSet(
                    account.getAccessKey(), account.getSecretKey(), zone, rr,
                    record.getRecordType(), PowerDnsLuaUtil.splitMultiValues(record.getRecordValue()),
                    record.getLoadBalance(), Long.valueOf(record.getTtl()),
                    record.getHealthCheckEnabled() != null && record.getHealthCheckEnabled() == 1,
                    record.getHealthCheckPort());
        }
        return powerDnsService.addDomainRecord(
                account.getAccessKey(), account.getSecretKey(), zone, rr,
                record.getRecordType(), record.getRecordValue(),
                Long.valueOf(record.getTtl()), record.getPriority(), record.getLine());
    }

    private void updateRecord(DnsProviderAccount account, String zone, String upstreamId, String rr, ExternalDnsRecord record) throws Exception {
        if (EAliasUtil.isEAliasType(record.getRecordType())) {
            eAliasSyncService.applyUpdateExternal(account, newExternalDomain(zone), record, rr, upstreamId);
            return;
        }
        ExternalDnsRecord existing = record.getId() != null ? externalDnsRecordMapper.selectById(record.getId()) : null;
        String previousHost = existing != null ? existing.getHostRecord() : null;
        String previousType = existing != null ? existing.getRecordType() : null;
        if (upstreamId != null && EAliasUtil.isEAliasUpstreamId(upstreamId)) {
            eAliasSyncService.applyDelete(account, zone, upstreamId,
                    EAliasSyncService.DOMAIN_TYPE_EXTERNAL, record.getId());
            String newUpstreamId = addRecord(account, zone, rr, record);
            record.setUpstreamRecordId(newUpstreamId);
            return;
        }
        if (powerDnsGeoRoutingService.supportsGeoRoutingRecord(record.getRecordType())) {
            PowerDnsGeoRoutingService.GeoSyncResult result = powerDnsGeoRoutingService.syncExternalGroup(
                    account.getAccessKey(), account.getSecretKey(), zone, rr,
                    record.getExternalDomainId(), record.getHostRecord(), record.getRecordType(),
                    record, null, previousHost, previousType);
            powerDnsGeoRoutingService.updateExternalSiblingUpstreamIds(
                    record.getExternalDomainId(), record.getHostRecord(), record.getRecordType(),
                    result.upstreamId(), record.getId());
            record.setUpstreamRecordId(result.upstreamId());
            if (previousHost != null && previousType != null
                    && (!Objects.equals(previousHost, record.getHostRecord())
                    || !Objects.equals(previousType, record.getRecordType()))) {
                powerDnsGeoRoutingService.updateExternalSiblingUpstreamIds(
                        record.getExternalDomainId(), previousHost, previousType,
                        result.previousUpstreamId(), record.getId());
            }
            return;
        }
        if (isRecordSet(record)) {
            String newId = powerDnsService.updateDomainRecordSet(
                    account.getAccessKey(), account.getSecretKey(), zone, upstreamId, rr,
                    record.getRecordType(), PowerDnsLuaUtil.splitMultiValues(record.getRecordValue()),
                    record.getLoadBalance(), Long.valueOf(record.getTtl()),
                    record.getHealthCheckEnabled() != null && record.getHealthCheckEnabled() == 1,
                    record.getHealthCheckPort());
            record.setUpstreamRecordId(newId);
            return;
        }
        String newId = powerDnsService.updateDomainRecord(
                account.getAccessKey(), account.getSecretKey(), zone, upstreamId, rr,
                record.getRecordType(), record.getRecordValue(),
                Long.valueOf(record.getTtl()), record.getPriority(), record.getLine());
        record.setUpstreamRecordId(newId);
    }

    private void deleteRecord(DnsProviderAccount account, String zone, String upstreamRecordId, ExternalDnsRecord record) throws Exception {
        if (record != null && EAliasUtil.isEAliasType(record.getRecordType())) {
            eAliasSyncService.applyDelete(account, zone, upstreamRecordId,
                    EAliasSyncService.DOMAIN_TYPE_EXTERNAL, record.getId());
            return;
        }
        if (upstreamRecordId != null && EAliasUtil.isEAliasUpstreamId(upstreamRecordId)) {
            eAliasSyncService.applyDelete(account, zone, upstreamRecordId, null, null);
            return;
        }
        if (record != null && powerDnsGeoRoutingService.supportsGeoRoutingRecord(record.getRecordType())) {
            PowerDnsGeoRoutingService.GeoSyncResult result = powerDnsGeoRoutingService.syncExternalGroup(
                    account.getAccessKey(), account.getSecretKey(), zone, buildRr(record),
                    record.getExternalDomainId(), record.getHostRecord(), record.getRecordType(),
                    null, record.getId(), null, null);
            powerDnsGeoRoutingService.updateExternalSiblingUpstreamIds(
                    record.getExternalDomainId(), record.getHostRecord(), record.getRecordType(),
                    result.upstreamId(), record.getId());
            return;
        }
        if (upstreamRecordId != null && upstreamRecordId.contains("|LUA|")) {
            powerDnsService.deleteDomainRecordSet(account.getAccessKey(), account.getSecretKey(), zone, upstreamRecordId);
        } else {
            powerDnsService.deleteDomainRecord(account.getAccessKey(), account.getSecretKey(), zone, upstreamRecordId);
        }
    }

    private void applyUpstreamStatus(DnsProviderAccount account, String zone, ExternalDnsRecord record) throws Exception {
        if (record == null) {
            return;
        }
        boolean enabled = record.getStatus() != null && record.getStatus() == 1;
        if (EAliasUtil.isEAliasType(record.getRecordType())) {
            if (record.getUpstreamRecordId() == null || record.getUpstreamRecordId().isBlank()) {
                return;
            }
            eAliasSyncService.applyStatus(account, zone, record.getUpstreamRecordId(),
                    EAliasSyncService.DOMAIN_TYPE_EXTERNAL, record.getId(), enabled);
            return;
        }
        if (powerDnsGeoRoutingService.supportsGeoRoutingRecord(record.getRecordType())) {
            PowerDnsGeoRoutingService.GeoSyncResult result = powerDnsGeoRoutingService.syncExternalGroup(
                    account.getAccessKey(), account.getSecretKey(), zone, buildRr(record),
                    record.getExternalDomainId(), record.getHostRecord(), record.getRecordType(),
                    record, null, null, null);
            powerDnsGeoRoutingService.updateExternalSiblingUpstreamIds(
                    record.getExternalDomainId(), record.getHostRecord(), record.getRecordType(),
                    result.upstreamId(), null);
            record.setUpstreamRecordId(result.upstreamId());
            return;
        }
        if (record.getUpstreamRecordId() == null || record.getUpstreamRecordId().isBlank()) {
            return;
        }
        powerDnsService.setDomainRecordStatus(account.getAccessKey(), account.getSecretKey(),
                zone, record.getUpstreamRecordId(), enabled);
    }

    private ExternalDomain newExternalDomain(String domain) {
        ExternalDomain externalDomain = new ExternalDomain();
        externalDomain.setDomain(domain);
        return externalDomain;
    }

    private boolean isRecordSet(ExternalDnsRecord record) {
        return record.getRecordMode() != null && record.getRecordMode() == 1;
    }

    private void withDomainLock(Long domainId, Runnable action) {
        withDomainLock(domainId, () -> {
            action.run();
            return null;
        });
    }

    private <T> T withDomainLock(Long domainId, Supplier<T> supplier) {
        ReentrantLock lock = domainLocks.computeIfAbsent(domainId, id -> new ReentrantLock());
        lock.lock();
        try {
            return supplier.get();
        } finally {
            lock.unlock();
        }
    }
}
