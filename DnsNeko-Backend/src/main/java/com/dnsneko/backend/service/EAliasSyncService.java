package com.dnsneko.backend.service;

import com.dnsneko.backend.entity.DnsProviderAccount;
import com.dnsneko.backend.entity.DnsRecord;
import com.dnsneko.backend.entity.ExternalDnsRecord;
import com.dnsneko.backend.entity.ExternalDomain;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.service.EAliasResolutionService.ResolvedAddresses;
import com.dnsneko.backend.util.EAliasUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EAliasSyncService {

    public static final String DOMAIN_TYPE_INTERNAL = "internal";
    public static final String DOMAIN_TYPE_EXTERNAL = "external";

    private final EAliasResolutionService eAliasResolutionService;
    private final EAliasUpdateTaskService eAliasUpdateTaskService;
    private final PowerDnsService powerDnsService;

    public String applyCreateInternal(DnsProviderAccount account, RootDomain rootDomain, Subdomain subdomain,
                                      DnsRecord record, String rr) throws Exception {
        validatePowerDns(account);
        String fullName = buildInternalFullName(rootDomain, subdomain, record.getHostRecord());
        ResolvedAddresses resolved = eAliasResolutionService.resolveTargetOrThrow(record.getRecordValue());
        boolean enabled = record.getStatus() == null || record.getStatus() == 1;
        pushUpstream(account, rootDomain.getDomain(), rr, resolved, record.getTtl(), enabled);
        return EAliasUtil.buildUpstreamRecordId(fullName, record.getRecordValue());
    }

    public void registerInternalTask(DnsProviderAccount account, RootDomain rootDomain, Subdomain subdomain,
                                     DnsRecord record, String rr) {
        String fullName = buildInternalFullName(rootDomain, subdomain, record.getHostRecord());
        ResolvedAddresses resolved = eAliasResolutionService.resolveTarget(record.getRecordValue());
        boolean enabled = record.getStatus() == null || record.getStatus() == 1;
        eAliasUpdateTaskService.saveOrUpdateTask(
                DOMAIN_TYPE_INTERNAL,
                record.getId(),
                rootDomain.getDomain(),
                record.getHostRecord(),
                rr,
                fullName,
                record.getRecordValue(),
                resolved,
                account.getId(),
                record.getUpstreamRecordId(),
                record.getTtl(),
                enabled
        );
    }

    public void applyUpdateInternal(DnsProviderAccount account, RootDomain rootDomain, Subdomain subdomain,
                                    DnsRecord record, String rr, String previousUpstreamId) throws Exception {
        validatePowerDns(account);
        String fullName = buildInternalFullName(rootDomain, subdomain, record.getHostRecord());
        ResolvedAddresses resolved = eAliasResolutionService.resolveTargetOrThrow(record.getRecordValue());
        boolean enabled = record.getStatus() == null || record.getStatus() == 1;
        pushUpstream(account, rootDomain.getDomain(), rr, resolved, record.getTtl(), enabled);
        String upstreamId = EAliasUtil.buildUpstreamRecordId(fullName, record.getRecordValue());
        record.setUpstreamRecordId(upstreamId);
        eAliasUpdateTaskService.saveOrUpdateTask(
                DOMAIN_TYPE_INTERNAL,
                record.getId(),
                rootDomain.getDomain(),
                record.getHostRecord(),
                rr,
                fullName,
                record.getRecordValue(),
                resolved,
                account.getId(),
                upstreamId,
                record.getTtl(),
                enabled
        );
        cleanupLegacyUpstreamIfRelocated(account, rootDomain.getDomain(), previousUpstreamId, upstreamId);
    }

    public String applyCreateExternal(DnsProviderAccount account, ExternalDomain domain,
                                      ExternalDnsRecord record, String rr) throws Exception {
        validatePowerDns(account);
        String fullName = buildExternalFullName(domain.getDomain(), record.getHostRecord());
        ResolvedAddresses resolved = eAliasResolutionService.resolveTargetOrThrow(record.getRecordValue());
        boolean enabled = record.getStatus() == null || record.getStatus() == 1;
        pushUpstream(account, domain.getDomain(), rr, resolved, record.getTtl(), enabled);
        return EAliasUtil.buildUpstreamRecordId(fullName, record.getRecordValue());
    }

    public void registerExternalTask(DnsProviderAccount account, ExternalDomain domain, ExternalDnsRecord record, String rr) {
        String fullName = buildExternalFullName(domain.getDomain(), record.getHostRecord());
        ResolvedAddresses resolved = eAliasResolutionService.resolveTarget(record.getRecordValue());
        boolean enabled = record.getStatus() == null || record.getStatus() == 1;
        eAliasUpdateTaskService.saveOrUpdateTask(
                DOMAIN_TYPE_EXTERNAL,
                record.getId(),
                domain.getDomain(),
                record.getHostRecord(),
                rr,
                fullName,
                record.getRecordValue(),
                resolved,
                account.getId(),
                record.getUpstreamRecordId(),
                record.getTtl(),
                enabled
        );
    }

    public void applyUpdateExternal(DnsProviderAccount account, ExternalDomain domain,
                                    ExternalDnsRecord record, String rr, String previousUpstreamId) throws Exception {
        validatePowerDns(account);
        String fullName = buildExternalFullName(domain.getDomain(), record.getHostRecord());
        ResolvedAddresses resolved = eAliasResolutionService.resolveTargetOrThrow(record.getRecordValue());
        boolean enabled = record.getStatus() == null || record.getStatus() == 1;
        pushUpstream(account, domain.getDomain(), rr, resolved, record.getTtl(), enabled);
        String upstreamId = EAliasUtil.buildUpstreamRecordId(fullName, record.getRecordValue());
        record.setUpstreamRecordId(upstreamId);
        eAliasUpdateTaskService.saveOrUpdateTask(
                DOMAIN_TYPE_EXTERNAL,
                record.getId(),
                domain.getDomain(),
                record.getHostRecord(),
                rr,
                fullName,
                record.getRecordValue(),
                resolved,
                account.getId(),
                upstreamId,
                record.getTtl(),
                enabled
        );
        cleanupLegacyUpstreamIfRelocated(account, domain.getDomain(), previousUpstreamId, upstreamId);
    }

    public void applyDelete(DnsProviderAccount account, String zoneName, String upstreamRecordId,
                            String domainType, Long dnsRecordId) throws Exception {
        if (upstreamRecordId != null && !upstreamRecordId.isBlank()) {
            powerDnsService.deleteEAliasRecord(account.getAccessKey(), account.getSecretKey(), zoneName, upstreamRecordId);
        }
        if (domainType != null && dnsRecordId != null) {
            eAliasUpdateTaskService.deleteByRecord(domainType, dnsRecordId);
        }
    }

    public void applyStatus(DnsProviderAccount account, String zoneName, String upstreamRecordId,
                            String domainType, Long dnsRecordId, boolean enabled) throws Exception {
        applyStatus(account, zoneName, upstreamRecordId, enabled);
        if (domainType != null && dnsRecordId != null) {
            eAliasUpdateTaskService.updateTaskStatus(domainType, dnsRecordId, enabled);
        }
    }

    public void applyStatus(DnsProviderAccount account, String zoneName, String upstreamRecordId, boolean enabled) throws Exception {
        if (upstreamRecordId == null || upstreamRecordId.isBlank()) {
            return;
        }
        powerDnsService.setEAliasRecordStatus(account.getAccessKey(), account.getSecretKey(), zoneName, upstreamRecordId, enabled);
    }

    private void pushUpstream(DnsProviderAccount account, String zoneName, String rr,
                                ResolvedAddresses resolved, Integer ttl, boolean enabled) throws Exception {
        if (resolved.isEmpty()) {
            throw new BusinessException(400, "E-ALIAS 目标域名未解析到任何 IP 地址");
        }
        powerDnsService.replaceEAliasLuaRecords(
                account.getAccessKey(),
                account.getSecretKey(),
                zoneName,
                rr,
                resolved.ipv4(),
                resolved.ipv6(),
                ttl == null ? 600L : ttl.longValue(),
                enabled
        );
    }

    /**
     * 仅当主机记录变更导致上游 rrset 位置变化时，删除旧位置的 LUA 记录。
     * 若仅目标域名变更，upstreamRecordId 会变但 FQDN 不变，此时已在原位置完成 REPLACE，不可再删除。
     */
    private void cleanupLegacyUpstreamIfRelocated(DnsProviderAccount account, String zoneName,
                                                String previousUpstreamId, String newUpstreamId) {
        if (previousUpstreamId == null || previousUpstreamId.isBlank()) {
            return;
        }
        if (previousUpstreamId.equals(newUpstreamId)) {
            return;
        }
        if (EAliasUtil.sameUpstreamLocation(previousUpstreamId, newUpstreamId)) {
            return;
        }
        try {
            if (EAliasUtil.isEAliasUpstreamId(previousUpstreamId) || previousUpstreamId.contains("|LUA|")) {
                powerDnsService.deleteEAliasRecord(account.getAccessKey(), account.getSecretKey(), zoneName, previousUpstreamId);
            }
        } catch (Exception e) {
            log.warn("[E-ALIAS] cleanup relocated upstream failed zone={} upstreamId={}: {}",
                    zoneName, previousUpstreamId, e.getMessage());
        }
    }

    private void validatePowerDns(DnsProviderAccount account) {
        if (account == null || !"powerdns".equalsIgnoreCase(account.getProvider())) {
            throw new BusinessException(400, "E-ALIAS 记录仅在上游 DNS 为 PowerDNS 时可用");
        }
    }

    public static String buildInternalFullName(RootDomain rootDomain, Subdomain subdomain, String hostRecord) {
        String relative = "@".equals(hostRecord)
                ? subdomain.getSubdomain()
                : hostRecord + "." + subdomain.getSubdomain();
        return relative + "." + rootDomain.getDomain() + ".";
    }

    public static String buildExternalFullName(String domain, String hostRecord) {
        String zone = domain + ".";
        if ("@".equals(hostRecord)) {
            return zone;
        }
        return hostRecord + "." + zone;
    }
}
