package com.dnsneko.backend.service;

import com.dnsneko.backend.constant.DomainStatusConstants;
import com.dnsneko.backend.constant.ExternalDomainNsStatusConstants;
import com.dnsneko.backend.entity.DnsProviderAccount;
import com.dnsneko.backend.entity.ExternalDomain;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.ExternalDomainMapper;
import com.dnsneko.backend.vo.ExternalDomainDnssecVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalDomainDnssecService {

    private static final int DNSSEC_TOGGLE_LIMIT = 2;
    private static final int DNSSEC_TOGGLE_WINDOW_SECONDS = 60;
    private static final String DNSSEC_TOGGLE_RATE_KEY_PREFIX = "external-domain:dnssec:";

    private final ExternalDomainMapper externalDomainMapper;
    private final ExternalDomainService externalDomainService;
    private final ExternalDomainSyncService externalDomainSyncService;
    private final PowerDnsService powerDnsService;
    private final SecurityThrottleService securityThrottleService;
    private final ExternalDomainCacheService externalDomainCacheService;
    private final ExternalDomainDnssecCacheService externalDomainDnssecCacheService;

    public ExternalDomainDnssecVO getDnssecStatus(Long userId, Long domainId) {
        ExternalDomain domain = externalDomainService.getOwnedDomain(domainId, userId);
        return buildStatus(domain);
    }

    @Transactional(rollbackFor = Exception.class)
    public ExternalDomainDnssecVO toggleDnssec(Long userId, Long domainId, boolean enabled) {
        securityThrottleService.ensureResourceActionAllowed(
                DNSSEC_TOGGLE_RATE_KEY_PREFIX + domainId,
                DNSSEC_TOGGLE_LIMIT,
                DNSSEC_TOGGLE_WINDOW_SECONDS,
                "RATE_DNSSEC_TOGGLE"
        );

        ExternalDomain domain = externalDomainService.getOwnedDomain(domainId, userId);
        assertDnssecOperable(domain);

        boolean currentlyEnabled = domain.getDnssecEnabled() != null && domain.getDnssecEnabled() == 1;
        if (currentlyEnabled == enabled) {
            return buildStatus(domain);
        }

        DnsProviderAccount account = externalDomainSyncService.loadUpstreamAccount();
        try {
            if (enabled) {
                powerDnsService.setZoneDnssecEnabled(account.getAccessKey(), account.getSecretKey(), domain.getDomain(), true);
                domain.setDnssecEnabled(1);
                List<String> dsRecords = loadDsRecordsFromUpstream(domain.getDomain());
                externalDomainDnssecCacheService.putDsRecords(domainId, dsRecords);
            } else {
                powerDnsService.setZoneDnssecEnabled(account.getAccessKey(), account.getSecretKey(), domain.getDomain(), false);
                domain.setDnssecEnabled(0);
                externalDomainDnssecCacheService.evict(domainId);
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("外部域名 DNSSEC 切换失败 domainId={} enabled={}", domainId, enabled, e);
            throw BusinessException.keyed(500, "dns.dnssec.operation_failed", e.getMessage());
        }

        externalDomainMapper.updateById(domain);
        externalDomainCacheService.evictUserDomainCaches(userId, domainId);
        return buildStatus(domain);
    }

    private ExternalDomainDnssecVO buildStatus(ExternalDomain domain) {
        ExternalDomainDnssecVO vo = new ExternalDomainDnssecVO();
        boolean enabled = domain.getDnssecEnabled() != null && domain.getDnssecEnabled() == 1;
        vo.setEnabled(enabled);
        if (!enabled) {
            vo.setDsRecords(Collections.emptyList());
            return vo;
        }
        vo.setDsRecords(fetchDsRecords(domain.getId(), domain.getDomain()));
        return vo;
    }

    private List<String> fetchDsRecords(Long domainId, String domainName) {
        return externalDomainDnssecCacheService.getDsRecords(domainId)
                .orElseGet(() -> {
                    List<String> dsRecords = loadDsRecordsFromUpstream(domainName);
                    externalDomainDnssecCacheService.putDsRecords(domainId, dsRecords);
                    return dsRecords;
                });
    }

    private List<String> loadDsRecordsFromUpstream(String domainName) {
        DnsProviderAccount account = externalDomainSyncService.loadUpstreamAccount();
        try {
            return powerDnsService.getZoneDelegationDsRecords(account.getAccessKey(), account.getSecretKey(), domainName);
        } catch (Exception e) {
            log.warn("获取外部域名 DS 记录失败 domain={}", domainName, e);
            return Collections.emptyList();
        }
    }

    private void assertDnssecOperable(ExternalDomain domain) {
        if (domain.getStatus() != null && domain.getStatus() != DomainStatusConstants.NORMAL
                && domain.getStatus() != DomainStatusConstants.FORBIDDEN) {
            throw BusinessException.keyed(403, "dns.dnssec.status_forbidden");
        }
        if (domain.getNsStatus() == null || domain.getNsStatus() != ExternalDomainNsStatusConstants.NORMAL) {
            throw BusinessException.keyed(400, "dns.dnssec.ns_required");
        }
    }
}
