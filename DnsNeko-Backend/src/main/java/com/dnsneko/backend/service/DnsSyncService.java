package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.constant.DomainStatusConstants;
import com.dnsneko.backend.entity.DnsProviderAccount;
import com.dnsneko.backend.entity.DnsRecord;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.mapper.DnsProviderAccountMapper;
import com.dnsneko.backend.mapper.DnsRecordMapper;
import com.dnsneko.backend.mapper.RootDomainMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.util.EAliasUtil;
import com.dnsneko.backend.util.PowerDnsLuaUtil;

@Slf4j
@Service
@RequiredArgsConstructor
public class DnsSyncService {

    private final SubdomainMapper subdomainMapper;
    private final RootDomainMapper rootDomainMapper;
    private final DnsRecordMapper dnsRecordMapper;
    private final DnsProviderAccountMapper dnsProviderAccountMapper;
    private final AliyunDnsService aliyunDnsService;
    private final TencentCloudDnsService tencentCloudDnsService;
    private final PowerDnsService powerDnsService;
    private final EAliasSyncService eAliasSyncService;
    private final PowerDnsGeoRoutingService powerDnsGeoRoutingService;

    private final ConcurrentHashMap<Long, ReentrantLock> subdomainLocks = new ConcurrentHashMap<>();

    public void syncRecord(Long recordId) {
        DnsRecord initialRecord = dnsRecordMapper.selectById(recordId);
        if (initialRecord == null) {
            return;
        }
        withSubdomainLock(initialRecord.getSubdomainId(), () -> {
            syncRecordInternal(recordId);
        });
    }

    public void deleteRecord(Long recordId) {
        DnsRecord initialRecord = dnsRecordMapper.selectById(recordId);
        if (initialRecord == null) {
            return;
        }
        withSubdomainLock(initialRecord.getSubdomainId(), () -> {
            DnsRecord record = dnsRecordMapper.selectById(recordId);
            if (record == null) {
                return;
            }
            if (record.getUpstreamRecordId() == null || record.getUpstreamRecordId().isBlank()) {
                return;
            }
            Subdomain subdomain = subdomainMapper.selectById(record.getSubdomainId());
            if (subdomain == null) {
                return;
            }
            RootDomain rootDomain = rootDomainMapper.selectById(subdomain.getRootDomainId());
            if (rootDomain == null) {
                return;
            }
            DnsProviderAccount account = dnsProviderAccountMapper.selectById(rootDomain.getAccountId());
            if (account == null) {
                return;
            }
            try {
                deleteDomainRecord(account, rootDomain, record.getUpstreamRecordId(), record);
                markRecordUnsynced(record);
            } catch (Exception e) {
                log.error("Failed to delete upstream record {}: {}", record.getId(), e.getMessage());
                String errorMessage = e.getMessage();
                if (errorMessage != null && (errorMessage.contains("The DNS record does not exist in your account")
                        || errorMessage.contains("DomainRecordNotBelongToUser")
                        || errorMessage.contains("RecordIdInvalid"))) {
                    markRecordUnsynced(record);
                    return;
                }
                throw new BusinessException(500, "删除解析记录失败: " + e.getMessage());
            }
        });
    }

    public void syncRecordStatus(Long recordId) {
        DnsRecord initialRecord = dnsRecordMapper.selectById(recordId);
        if (initialRecord == null) {
            return;
        }
        withSubdomainLock(initialRecord.getSubdomainId(), () -> {
            syncRecordStatusInternal(recordId);
        });
    }

    private void syncRecordInternal(Long recordId) {
        DnsRecord record = dnsRecordMapper.selectById(recordId);
        if (record == null || record.getDeleted() == 1) {
            return;
        }
        Subdomain subdomain = subdomainMapper.selectById(record.getSubdomainId());
        if (subdomain == null) {
            throw new BusinessException(500, "域名不存在");
        }
        RootDomain rootDomain = rootDomainMapper.selectById(subdomain.getRootDomainId());
        if (rootDomain == null) {
            throw new BusinessException(500, "根域名不存在");
        }
        if (shouldKeepUpstreamRemoved(subdomain, rootDomain)) {
            markRecordUnsynced(record);
            return;
        }
        DnsProviderAccount account = dnsProviderAccountMapper.selectById(rootDomain.getAccountId());
        if (account == null) {
            throw new BusinessException(500, "DNS账号配置异常");
        }

        try {
            String fullRr = buildFullRr(record, subdomain);
            boolean shouldAdd = record.getUpstreamRecordId() == null || record.getUpstreamRecordId().isBlank();
            if (shouldAdd) {
                String recordIdValue = addDomainRecord(account, rootDomain, subdomain, fullRr, record);
                record.setUpstreamRecordId(recordIdValue);
                if (EAliasUtil.isEAliasType(record.getRecordType())) {
                    eAliasSyncService.registerInternalTask(account, rootDomain, subdomain, record, fullRr);
                }
            } else {
                updateDomainRecord(account, rootDomain, subdomain, record.getUpstreamRecordId(), fullRr, record);
            }
            applyUpstreamRecordStatus(account, rootDomain, record);
            record.setSyncStatus(1);
            record.setSyncError(null);
            dnsRecordMapper.updateById(record);
        } catch (Exception e) {
            log.error("Failed to sync upstream record {}: {}", record.getId(), e.getMessage());
            record.setSyncStatus(2);
            record.setSyncError(e.getMessage());
            dnsRecordMapper.updateById(record);
            throw new BusinessException(500, "同步解析记录失败: " + e.getMessage());
        }
    }

    private void syncRecordStatusInternal(Long recordId) {
        DnsRecord record = dnsRecordMapper.selectById(recordId);
        if (record == null || record.getDeleted() == 1) {
            return;
        }
        Subdomain subdomain = subdomainMapper.selectById(record.getSubdomainId());
        if (subdomain == null) {
            throw new BusinessException(500, "域名不存在");
        }
        RootDomain rootDomain = rootDomainMapper.selectById(subdomain.getRootDomainId());
        if (rootDomain == null) {
            throw new BusinessException(500, "根域名不存在");
        }
        if (shouldKeepUpstreamRemoved(subdomain, rootDomain)) {
            markRecordUnsynced(record);
            return;
        }
        if (record.getUpstreamRecordId() == null || record.getUpstreamRecordId().isBlank()) {
            syncRecordInternal(recordId);
            return;
        }
        DnsProviderAccount account = dnsProviderAccountMapper.selectById(rootDomain.getAccountId());
        if (account == null) {
            throw new BusinessException(500, "DNS账号配置异常");
        }
        try {
            applyUpstreamRecordStatus(account, rootDomain, record);
            record.setSyncStatus(1);
            record.setSyncError(null);
            dnsRecordMapper.updateById(record);
        } catch (Exception e) {
            log.error("Failed to set upstream record status {}: {}", record.getId(), e.getMessage());
            record.setSyncStatus(2);
            record.setSyncError(e.getMessage());
            dnsRecordMapper.updateById(record);
            throw new BusinessException(500, "设置解析状态失败: " + e.getMessage());
        }
    }

    /**
     * 上游优先新增：仅调上游 API，返回 upstreamRecordId。不写本地表。
     * 由调用方在成功后再执行 dnsRecordMapper.insert，失败则抛出 BusinessException（本地不落盘）。
     */
    public String applyCreate(Subdomain subdomain, RootDomain rootDomain, DnsRecord desired) {
        validateOperable(subdomain, rootDomain);
        DnsProviderAccount account = loadAccount(rootDomain);
        return callWithSubdomainLock(subdomain.getId(), () -> {
            try {
                String fullRr = buildFullRr(desired, subdomain);
                String upstreamId = addDomainRecord(account, rootDomain, subdomain, fullRr, desired);
                DnsRecord copy = new DnsRecord();
                copy.setUpstreamRecordId(upstreamId);
                copy.setStatus(desired.getStatus());
                applyUpstreamRecordStatus(account, rootDomain, copy);
                return upstreamId;
            } catch (BusinessException e) {
                throw e;
            } catch (Exception e) {
                log.error("applyCreate failed for subdomain {}: {}", subdomain.getId(), e.getMessage(), e);
                throw new BusinessException(500, "同步解析记录失败: " + e.getMessage());
            }
        });
    }

    /**
     * 上游优先更新：仅调上游 API。desired 需携带当前 upstreamRecordId 与期望的字段。
     * 若 desired.upstreamRecordId 为空则执行新增并回填。
     */
    public void applyUpdate(Subdomain subdomain, RootDomain rootDomain, DnsRecord desired) {
        validateOperable(subdomain, rootDomain);
        DnsProviderAccount account = loadAccount(rootDomain);
        withSubdomainLock(subdomain.getId(), () -> {
            try {
                String fullRr = buildFullRr(desired, subdomain);
                boolean shouldAdd = desired.getUpstreamRecordId() == null || desired.getUpstreamRecordId().isBlank();
                if (shouldAdd) {
                    String upstreamId = addDomainRecord(account, rootDomain, subdomain, fullRr, desired);
                    desired.setUpstreamRecordId(upstreamId);
                } else {
                    updateDomainRecord(account, rootDomain, subdomain, desired.getUpstreamRecordId(), fullRr, desired);
                }
                applyUpstreamRecordStatus(account, rootDomain, desired);
            } catch (BusinessException e) {
                throw e;
            } catch (Exception e) {
                log.error("applyUpdate failed for record {}: {}", desired.getId(), e.getMessage(), e);
                throw new BusinessException(500, "同步解析记录失败: " + e.getMessage());
            }
        });
    }

    public void applyDelete(Subdomain subdomain, RootDomain rootDomain, String upstreamRecordId) {
        applyDelete(subdomain, rootDomain, upstreamRecordId, null);
    }

    public void applyDelete(Subdomain subdomain, RootDomain rootDomain, String upstreamRecordId, DnsRecord record) {
        if (upstreamRecordId == null || upstreamRecordId.isBlank()) {
            if (record != null && EAliasUtil.isEAliasType(record.getRecordType()) && record.getId() != null) {
                DnsProviderAccount account = loadAccount(rootDomain);
                try {
                    eAliasSyncService.applyDelete(account, rootDomain.getDomain(), null,
                            EAliasSyncService.DOMAIN_TYPE_INTERNAL, record.getId());
                } catch (Exception e) {
                    log.warn("applyDelete E-ALIAS task cleanup failed for record {}: {}", record.getId(), e.getMessage());
                }
            }
            return;
        }
        DnsProviderAccount account = loadAccount(rootDomain);
        withSubdomainLock(subdomain.getId(), () -> {
            try {
                deleteDomainRecord(account, rootDomain, upstreamRecordId, record);
            } catch (Exception e) {
                String msg = e.getMessage();
                if (msg != null && (msg.contains("The DNS record does not exist in your account")
                        || msg.contains("DomainRecordNotBelongToUser")
                        || msg.contains("RecordIdInvalid"))) {
                    return;
                }
                log.error("applyDelete failed for upstreamId {}: {}", upstreamRecordId, msg, e);
                throw new BusinessException(500, "删除解析记录失败: " + msg);
            }
        });
    }

    /**
     * 上游优先删除：调上游 API。对“记录不存在/不属于当前账号”视为成功。失败则抛出，由调用方决定是否删除本地。
     */
    public void applyDeleteRecord(Subdomain subdomain, RootDomain rootDomain, DnsRecord record) {
        if (record == null) {
            return;
        }
        applyDelete(subdomain, rootDomain, record.getUpstreamRecordId(), record);
    }

    /**
     * 上游优先设置状态。desired 需携带 upstreamRecordId 与期望 status。
     */
    public void applyStatus(Subdomain subdomain, RootDomain rootDomain, DnsRecord desired) {
        validateOperable(subdomain, rootDomain);
        if (desired.getUpstreamRecordId() == null || desired.getUpstreamRecordId().isBlank()) {
            // 未同步的记录 → 采用 applyUpdate 路径执行新增+状态
            applyUpdate(subdomain, rootDomain, desired);
            return;
        }
        DnsProviderAccount account = loadAccount(rootDomain);
        withSubdomainLock(subdomain.getId(), () -> {
            try {
                applyUpstreamRecordStatus(account, rootDomain, desired);
            } catch (BusinessException e) {
                throw e;
            } catch (Exception e) {
                log.error("applyStatus failed for record {}: {}", desired.getId(), e.getMessage(), e);
                throw new BusinessException(500, "设置解析状态失败: " + e.getMessage());
            }
        });
    }

    private void validateOperable(Subdomain subdomain, RootDomain rootDomain) {
        if (shouldKeepUpstreamRemoved(subdomain, rootDomain)) {
            throw new BusinessException(403, "当前域名状态不允许同步解析");
        }
    }

    private DnsProviderAccount loadAccount(RootDomain rootDomain) {
        DnsProviderAccount account = dnsProviderAccountMapper.selectById(rootDomain.getAccountId());
        if (account == null) {
            throw new BusinessException(500, "DNS账号配置异常");
        }
        return account;
    }

    public void suspendSubdomainResolution(Long subdomainId) {
        withSubdomainLock(subdomainId, () -> {
            Subdomain subdomain = subdomainMapper.selectById(subdomainId);
            if (subdomain == null) {
                return;
            }
            RootDomain rootDomain = rootDomainMapper.selectById(subdomain.getRootDomainId());
            if (rootDomain == null) {
                return;
            }
            DnsProviderAccount account = dnsProviderAccountMapper.selectById(rootDomain.getAccountId());
            if (account == null) {
                return;
            }

            List<DnsRecord> records = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                    .eq(DnsRecord::getSubdomainId, subdomain.getId())
                    .eq(DnsRecord::getDeleted, 0));

            for (DnsRecord record : records) {
                if (record.getUpstreamRecordId() == null || record.getUpstreamRecordId().isBlank()) {
                    continue;
                }
                try {
                    deleteDomainRecord(account, rootDomain, record.getUpstreamRecordId(), record);
                    markRecordUnsynced(record);
                } catch (Exception e) {
                    log.error("Failed to delete upstream record for subdomain {}: {}", subdomain.getFullDomain(), e.getMessage());
                    String errorMessage = e.getMessage();
                    if (errorMessage != null && errorMessage.contains("The DNS record does not exist in your account")) {
                        markRecordUnsynced(record);
                    }
                }
            }
        });
    }

    public void restoreSubdomainResolution(Long subdomainId) {
        withSubdomainLock(subdomainId, () -> {
            Subdomain subdomain = subdomainMapper.selectById(subdomainId);
            if (subdomain == null) {
                return;
            }
            if (isExpired(subdomain)) {
                return;
            }
            if (subdomain.getStatus() != DomainStatusConstants.NORMAL && subdomain.getStatus() != DomainStatusConstants.FORBIDDEN) {
                return;
            }

            RootDomain rootDomain = rootDomainMapper.selectById(subdomain.getRootDomainId());
            if (rootDomain == null) {
                return;
            }
            if (rootDomain.getStatus() != 0) {
                return;
            }
            if (rootDomain.getAllowOperation() == null || rootDomain.getAllowOperation() != 1) {
                return;
            }

            DnsProviderAccount account = dnsProviderAccountMapper.selectById(rootDomain.getAccountId());
            if (account == null) {
                log.error("Failed to restore DNS records for subdomain {}: DNS account not found", subdomain.getFullDomain());
                return;
            }

            List<DnsRecord> records = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                    .eq(DnsRecord::getSubdomainId, subdomain.getId())
                    .eq(DnsRecord::getDeleted, 0));

            for (DnsRecord record : records) {
                boolean hasUpstreamRecordId = record.getUpstreamRecordId() != null && !record.getUpstreamRecordId().isBlank();
                boolean alreadySynced = record.getSyncStatus() != null && record.getSyncStatus() == 1;
                if (hasUpstreamRecordId && alreadySynced) {
                    continue;
                }
                try {
                    String fullRr;
                    if ("@".equals(record.getHostRecord())) {
                        fullRr = subdomain.getSubdomain();
                    } else {
                        fullRr = record.getHostRecord() + "." + subdomain.getSubdomain();
                    }

                    String recordId = addDomainRecord(account, rootDomain, subdomain, fullRr, record);
                    record.setUpstreamRecordId(recordId);
                    if (EAliasUtil.isEAliasType(record.getRecordType())) {
                        eAliasSyncService.registerInternalTask(account, rootDomain, subdomain, record, fullRr);
                    }
                    applyUpstreamRecordStatus(account, rootDomain, record);
                    record.setSyncStatus(1);
                    record.setSyncError(null);
                    dnsRecordMapper.updateById(record);
                } catch (Exception e) {
                    log.error("Failed to restore upstream record for subdomain {}: {}", subdomain.getFullDomain(), e.getMessage());
                    record.setSyncStatus(2);
                    record.setSyncError(e.getMessage());
                    dnsRecordMapper.updateById(record);
                }
            }
        });
    }

    private boolean isExpired(Subdomain subdomain) {
        return subdomain.getExpireTime() != null && !subdomain.getExpireTime().isAfter(LocalDateTime.now());
    }

    private boolean shouldKeepUpstreamRemoved(Subdomain subdomain, RootDomain rootDomain) {
        if (subdomain == null || rootDomain == null) {
            return true;
        }
        if (isExpired(subdomain)) {
            return true;
        }
        if (subdomain.getStatus() != DomainStatusConstants.NORMAL && subdomain.getStatus() != DomainStatusConstants.FORBIDDEN) {
            return true;
        }
        if (rootDomain.getStatus() != 0) {
            return true;
        }
        return rootDomain.getAllowOperation() == null || rootDomain.getAllowOperation() != 1;
    }

    public void registerEAliasTaskIfNeeded(Subdomain subdomain, RootDomain rootDomain, DnsRecord record) {
        if (!EAliasUtil.isEAliasType(record.getRecordType()) || record.getId() == null) {
            return;
        }
        DnsProviderAccount account = loadAccount(rootDomain);
        eAliasSyncService.registerInternalTask(account, rootDomain, subdomain, record, buildFullRr(record, subdomain));
    }

    private String buildFullRr(DnsRecord record, Subdomain subdomain) {
        if ("@".equals(record.getHostRecord())) {
            return subdomain.getSubdomain();
        }
        return record.getHostRecord() + "." + subdomain.getSubdomain();
    }

    private void applyUpstreamRecordStatus(DnsProviderAccount account, RootDomain rootDomain, DnsRecord record) throws Exception {
        if (record == null) {
            return;
        }
        if (EAliasUtil.isEAliasType(record.getRecordType())) {
            if ("powerdns".equalsIgnoreCase(account.getProvider())) {
                if (record.getUpstreamRecordId() == null || record.getUpstreamRecordId().isBlank()) {
                    return;
                }
                eAliasSyncService.applyStatus(account, rootDomain.getDomain(), record.getUpstreamRecordId(),
                        EAliasSyncService.DOMAIN_TYPE_INTERNAL, record.getId(),
                        record.getStatus() != null && record.getStatus() == 1);
            }
            return;
        }
        if ("tencentcloud".equalsIgnoreCase(account.getProvider())) {
            if (record.getUpstreamRecordId() == null || record.getUpstreamRecordId().isBlank()) {
                return;
            }
            tencentCloudDnsService.setDomainRecordStatus(
                    account.getAccessKey(),
                    account.getSecretKey(),
                    rootDomain.getDomain(),
                    record.getUpstreamRecordId(),
                    record.getStatus() != null && record.getStatus() == 1
            );
            return;
        }
        if ("powerdns".equalsIgnoreCase(account.getProvider())) {
            if (powerDnsGeoRoutingService.supportsGeoRoutingRecord(record.getRecordType())) {
                Subdomain subdomain = subdomainMapper.selectById(record.getSubdomainId());
                if (subdomain != null) {
                    String fullRr = buildFullRr(record, subdomain);
                    PowerDnsGeoRoutingService.GeoSyncResult result = powerDnsGeoRoutingService.syncInternalGroup(
                            account.getAccessKey(), account.getSecretKey(), rootDomain.getDomain(), fullRr,
                            record.getSubdomainId(), record.getHostRecord(), record.getRecordType(),
                            record, null, null, null);
                    powerDnsGeoRoutingService.updateInternalSiblingUpstreamIds(
                            record.getSubdomainId(), record.getHostRecord(), record.getRecordType(),
                            result.upstreamId(), null);
                    record.setUpstreamRecordId(result.upstreamId());
                }
                return;
            }
            if (record.getUpstreamRecordId() == null || record.getUpstreamRecordId().isBlank()) {
                return;
            }
            powerDnsService.setDomainRecordStatus(
                    account.getAccessKey(),
                    account.getSecretKey(),
                    rootDomain.getDomain(),
                    record.getUpstreamRecordId(),
                    record.getStatus() != null && record.getStatus() == 1
            );
            return;
        }
        if (record.getUpstreamRecordId() == null || record.getUpstreamRecordId().isBlank()) {
            return;
        }
        aliyunDnsService.setDomainRecordStatus(
                account.getAccessKey(),
                account.getSecretKey(),
                record.getUpstreamRecordId(),
                record.getStatus() != null && record.getStatus() == 1
        );
    }

    private String addDomainRecord(DnsProviderAccount account, RootDomain rootDomain, Subdomain subdomain,
                                   String fullRr, DnsRecord record) throws Exception {
        String targetLine = record.getLine();
        if (EAliasUtil.isEAliasType(record.getRecordType())) {
            if (!"powerdns".equalsIgnoreCase(account.getProvider())) {
                throw new BusinessException(400, "E-ALIAS 记录仅支持 PowerDNS 上游");
            }
            return eAliasSyncService.applyCreateInternal(account, rootDomain, subdomain, record, fullRr);
        }
        if ("powerdns".equalsIgnoreCase(account.getProvider())
                && powerDnsGeoRoutingService.supportsGeoRoutingRecord(record.getRecordType())) {
            PowerDnsGeoRoutingService.GeoSyncResult result = powerDnsGeoRoutingService.syncInternalGroup(
                    account.getAccessKey(), account.getSecretKey(), rootDomain.getDomain(), fullRr,
                    record.getSubdomainId(), record.getHostRecord(), record.getRecordType(),
                    record, null, null, null);
            powerDnsGeoRoutingService.updateInternalSiblingUpstreamIds(
                    record.getSubdomainId(), record.getHostRecord(), record.getRecordType(),
                    result.upstreamId(), null);
            return result.upstreamId();
        }
        if (isPowerDnsRecordSet(record)) {
            if (!"powerdns".equalsIgnoreCase(account.getProvider())) {
                throw new BusinessException(400, "记录集仅支持 PowerDNS 上游");
            }
            return powerDnsService.addDomainRecordSet(
                    account.getAccessKey(),
                    account.getSecretKey(),
                    rootDomain.getDomain(),
                    fullRr,
                    record.getRecordType(),
                    PowerDnsLuaUtil.splitMultiValues(record.getRecordValue()),
                    record.getLoadBalance(),
                    Long.valueOf(record.getTtl()),
                    isHealthCheckEnabled(record),
                    record.getHealthCheckPort()
            );
        }
        if ("tencentcloud".equalsIgnoreCase(account.getProvider())) {
            return tencentCloudDnsService.addDomainRecord(
                    account.getAccessKey(),
                    account.getSecretKey(),
                    rootDomain.getDomain(),
                    fullRr,
                    record.getRecordType(),
                    record.getRecordValue(),
                    Long.valueOf(record.getTtl()),
                    record.getPriority(),
                    targetLine
            );
        }
        if ("powerdns".equalsIgnoreCase(account.getProvider())) {
            return powerDnsService.addDomainRecord(
                    account.getAccessKey(),
                    account.getSecretKey(),
                    rootDomain.getDomain(),
                    fullRr,
                    record.getRecordType(),
                    record.getRecordValue(),
                    Long.valueOf(record.getTtl()),
                    record.getPriority(),
                    targetLine
            );
        }
        return aliyunDnsService.addDomainRecord(
                account.getAccessKey(),
                account.getSecretKey(),
                rootDomain.getDomain(),
                fullRr,
                record.getRecordType(),
                record.getRecordValue(),
                Long.valueOf(record.getTtl()),
                record.getPriority(),
                targetLine
        );
    }

    private void updateDomainRecord(DnsProviderAccount account, RootDomain rootDomain, Subdomain subdomain,
                                    String upstreamRecordId, String fullRr, DnsRecord record) throws Exception {
        String targetLine = record.getLine();
        DnsRecord existing = record.getId() != null ? dnsRecordMapper.selectById(record.getId()) : null;
        String previousHost = existing != null ? existing.getHostRecord() : null;
        String previousType = existing != null ? existing.getRecordType() : null;
        if (EAliasUtil.isEAliasType(record.getRecordType())) {
            if (!"powerdns".equalsIgnoreCase(account.getProvider())) {
                throw new BusinessException(400, "E-ALIAS 记录仅支持 PowerDNS 上游");
            }
            eAliasSyncService.applyUpdateInternal(account, rootDomain, subdomain, record, fullRr, upstreamRecordId);
            return;
        }
        if ("powerdns".equalsIgnoreCase(account.getProvider())
                && powerDnsGeoRoutingService.supportsGeoRoutingRecord(record.getRecordType())) {
            PowerDnsGeoRoutingService.GeoSyncResult result = powerDnsGeoRoutingService.syncInternalGroup(
                    account.getAccessKey(), account.getSecretKey(), rootDomain.getDomain(), fullRr,
                    record.getSubdomainId(), record.getHostRecord(), record.getRecordType(),
                    record, null, previousHost, previousType);
            powerDnsGeoRoutingService.updateInternalSiblingUpstreamIds(
                    record.getSubdomainId(), record.getHostRecord(), record.getRecordType(),
                    result.upstreamId(), record.getId());
            record.setUpstreamRecordId(result.upstreamId());
            if (previousHost != null && previousType != null
                    && (!previousHost.equals(record.getHostRecord()) || !previousType.equals(record.getRecordType()))) {
                powerDnsGeoRoutingService.updateInternalSiblingUpstreamIds(
                        record.getSubdomainId(), previousHost, previousType,
                        result.previousUpstreamId(), record.getId());
            }
            return;
        }
        if (upstreamRecordId != null && EAliasUtil.isEAliasUpstreamId(upstreamRecordId)) {
            if (!"powerdns".equalsIgnoreCase(account.getProvider())) {
                throw new BusinessException(400, "E-ALIAS 记录仅支持 PowerDNS 上游");
            }
            eAliasSyncService.applyDelete(account, rootDomain.getDomain(), upstreamRecordId,
                    EAliasSyncService.DOMAIN_TYPE_INTERNAL, record.getId());
            String newUpstreamId = addDomainRecord(account, rootDomain, subdomain, fullRr, record);
            record.setUpstreamRecordId(newUpstreamId);
            return;
        }
        if (isPowerDnsRecordSet(record)) {
            if (!"powerdns".equalsIgnoreCase(account.getProvider())) {
                throw new BusinessException(400, "记录集仅支持 PowerDNS 上游");
            }
            String newRecordId = powerDnsService.updateDomainRecordSet(
                    account.getAccessKey(),
                    account.getSecretKey(),
                    rootDomain.getDomain(),
                    upstreamRecordId,
                    fullRr,
                    record.getRecordType(),
                    PowerDnsLuaUtil.splitMultiValues(record.getRecordValue()),
                    record.getLoadBalance(),
                    Long.valueOf(record.getTtl()),
                    isHealthCheckEnabled(record),
                    record.getHealthCheckPort()
            );
            record.setUpstreamRecordId(newRecordId);
            return;
        }
        if ("tencentcloud".equalsIgnoreCase(account.getProvider())) {
            tencentCloudDnsService.updateDomainRecord(
                    account.getAccessKey(),
                    account.getSecretKey(),
                    rootDomain.getDomain(),
                    upstreamRecordId,
                    fullRr,
                    record.getRecordType(),
                    record.getRecordValue(),
                    Long.valueOf(record.getTtl()),
                    record.getPriority(),
                    targetLine
            );
            return;
        }
        if ("powerdns".equalsIgnoreCase(account.getProvider())) {
            String newRecordId = powerDnsService.updateDomainRecord(
                    account.getAccessKey(),
                    account.getSecretKey(),
                    rootDomain.getDomain(),
                    upstreamRecordId,
                    fullRr,
                    record.getRecordType(),
                    record.getRecordValue(),
                    Long.valueOf(record.getTtl()),
                    record.getPriority(),
                    targetLine
            );
            record.setUpstreamRecordId(newRecordId);
            return;
        }
        aliyunDnsService.updateDomainRecord(
                account.getAccessKey(),
                account.getSecretKey(),
                rootDomain.getDomain(),
                upstreamRecordId,
                fullRr,
                record.getRecordType(),
                record.getRecordValue(),
                Long.valueOf(record.getTtl()),
                record.getPriority(),
                targetLine
        );
    }

    private void deleteDomainRecord(DnsProviderAccount account, RootDomain rootDomain, String upstreamRecordId,
                                    DnsRecord record) throws Exception {
        if (record != null && EAliasUtil.isEAliasType(record.getRecordType())) {
            eAliasSyncService.applyDelete(account, rootDomain.getDomain(), upstreamRecordId,
                    EAliasSyncService.DOMAIN_TYPE_INTERNAL, record.getId());
            return;
        }
        if (upstreamRecordId != null && EAliasUtil.isEAliasUpstreamId(upstreamRecordId)) {
            eAliasSyncService.applyDelete(account, rootDomain.getDomain(), upstreamRecordId, null, null);
            return;
        }
        if ("tencentcloud".equalsIgnoreCase(account.getProvider())) {
            tencentCloudDnsService.deleteDomainRecord(
                    account.getAccessKey(),
                    account.getSecretKey(),
                    rootDomain.getDomain(),
                    upstreamRecordId
            );
            return;
        }
        if ("powerdns".equalsIgnoreCase(account.getProvider())) {
            if (record != null && powerDnsGeoRoutingService.supportsGeoRoutingRecord(record.getRecordType())) {
                Subdomain subdomain = subdomainMapper.selectById(record.getSubdomainId());
                if (subdomain != null) {
                    String fullRr = buildFullRr(record, subdomain);
                    PowerDnsGeoRoutingService.GeoSyncResult result = powerDnsGeoRoutingService.syncInternalGroup(
                            account.getAccessKey(), account.getSecretKey(), rootDomain.getDomain(), fullRr,
                            record.getSubdomainId(), record.getHostRecord(), record.getRecordType(),
                            null, record.getId(), null, null);
                    powerDnsGeoRoutingService.updateInternalSiblingUpstreamIds(
                            record.getSubdomainId(), record.getHostRecord(), record.getRecordType(),
                            result.upstreamId(), record.getId());
                }
                return;
            }
            if (upstreamRecordId != null && upstreamRecordId.contains("|LUA|")) {
                powerDnsService.deleteDomainRecordSet(
                        account.getAccessKey(),
                        account.getSecretKey(),
                        rootDomain.getDomain(),
                        upstreamRecordId
                );
            } else {
                powerDnsService.deleteDomainRecord(
                        account.getAccessKey(),
                        account.getSecretKey(),
                        rootDomain.getDomain(),
                        upstreamRecordId
                );
            }
            return;
        }
        aliyunDnsService.deleteDomainRecord(account.getAccessKey(), account.getSecretKey(), upstreamRecordId);
    }

    private boolean isPowerDnsRecordSet(DnsRecord record) {
        return record.getRecordMode() != null && record.getRecordMode() == 1;
    }

    private boolean isHealthCheckEnabled(DnsRecord record) {
        return record.getHealthCheckEnabled() != null && record.getHealthCheckEnabled() == 1;
    }

    public void suspendRootDomainSubdomains(Long rootDomainId) {
        List<Subdomain> subdomains = subdomainMapper.selectList(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getRootDomainId, rootDomainId));
        for (Subdomain subdomain : subdomains) {
            suspendSubdomainResolution(subdomain.getId());
        }
    }

    public void restoreRootDomainSubdomains(Long rootDomainId) {
        List<Subdomain> subdomains = subdomainMapper.selectList(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getRootDomainId, rootDomainId));
        for (Subdomain subdomain : subdomains) {
            restoreSubdomainResolution(subdomain.getId());
        }
    }

    private void markRecordUnsynced(DnsRecord record) {
        record.setUpstreamRecordId(null);
        record.setSyncStatus(0);
        record.setSyncError(null);
        dnsRecordMapper.updateById(record);
    }

    private void withSubdomainLock(Long subdomainId, Runnable action) {
        ReentrantLock lock = subdomainLocks.computeIfAbsent(subdomainId, key -> new ReentrantLock());
        lock.lock();
        try {
            action.run();
        } finally {
            try {
                lock.unlock();
            } finally {
                if (!lock.isLocked() && !lock.hasQueuedThreads()) {
                    subdomainLocks.remove(subdomainId, lock);
                }
            }
        }
    }

    private <T> T callWithSubdomainLock(Long subdomainId, Supplier<T> action) {
        ReentrantLock lock = subdomainLocks.computeIfAbsent(subdomainId, key -> new ReentrantLock());
        lock.lock();
        try {
            return action.get();
        } finally {
            try {
                lock.unlock();
            } finally {
                if (!lock.isLocked() && !lock.hasQueuedThreads()) {
                    subdomainLocks.remove(subdomainId, lock);
                }
            }
        }
    }
}
