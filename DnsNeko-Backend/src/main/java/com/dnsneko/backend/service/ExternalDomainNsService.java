package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.constant.ExternalDomainNsStatusConstants;
import com.dnsneko.backend.entity.ExternalDnsRecord;
import com.dnsneko.backend.entity.ExternalDomain;
import com.dnsneko.backend.mapper.ExternalDnsRecordMapper;
import com.dnsneko.backend.mapper.ExternalDomainMapper;
import com.dnsneko.backend.util.DnsLookupUtil;
import com.dnsneko.backend.util.ExternalDomainNameUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dnsneko.backend.exception.BusinessException;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalDomainNsService {

    private static final long MANUAL_REFRESH_COOLDOWN_MS = 60_000L;

    private final ConcurrentHashMap<Long, Long> manualRefreshTimestamps = new ConcurrentHashMap<>();

    private final ExternalDomainMapper externalDomainMapper;
    private final ExternalDnsRecordMapper externalDnsRecordMapper;
    private final ExternalDomainSyncService externalDomainSyncService;
    private final SystemConfigService systemConfigService;
    private final NotificationService notificationService;
    private final ExternalDomainDnsLookupService externalDomainDnsLookupService;
    private final ExternalDomainCacheService externalDomainCacheService;

    private enum NsEvaluation {
        VALID,
        INVALID,
        QUERY_UNAVAILABLE
    }

    /**
     * 判定 NS 是否指向预期：
     * - 站内存在且 NS 状态正常的父级域名：仅检查父 zone 内当前层级启用的 NS 委派记录
     * - 否则：查询全网 DNS，需存在指向预期 NS 的记录
     */
    public boolean isNsPointingExpected(ExternalDomain domain) {
        return evaluateNs(domain) == NsEvaluation.VALID;
    }

    private NsEvaluation evaluateNs(ExternalDomain domain) {
        List<String> expected = systemConfigService.getExternalDomainNsServers();
        if (expected.isEmpty()) {
            return NsEvaluation.INVALID;
        }
        ExternalDomain nsNormalParent = getNsNormalParent(domain);
        if (nsNormalParent != null) {
            return checkParentDelegationNs(nsNormalParent, domain.getDomain(), expected)
                    ? NsEvaluation.VALID
                    : NsEvaluation.INVALID;
        }
        return switch (externalDomainDnsLookupService.lookupNsOutcome(domain.getDomain(), expected)) {
            case MATCH -> NsEvaluation.VALID;
            case NO_MATCH -> NsEvaluation.INVALID;
            case ALL_QUERIES_FAILED -> NsEvaluation.QUERY_UNAVAILABLE;
        };
    }

    @Transactional(rollbackFor = Exception.class)
    public void refreshNsStatus(ExternalDomain domain) {
        int previousNs = domain.getNsStatus() != null ? domain.getNsStatus() : ExternalDomainNsStatusConstants.ABNORMAL;
        NsEvaluation evaluation = evaluateNs(domain);
        if (evaluation == NsEvaluation.QUERY_UNAVAILABLE && previousNs == ExternalDomainNsStatusConstants.NORMAL) {
            log.warn("Skip NS downgrade for {} because all DNS query providers failed", domain.getDomain());
            return;
        }
        ExternalDomain nsNormalParent = getNsNormalParent(domain);
        if (evaluation == NsEvaluation.VALID) {
            handleNsBecameValid(domain, previousNs);
        } else {
            handleNsBecameInvalid(domain, previousNs, nsNormalParent);
        }
        int newNs = domain.getNsStatus() != null ? domain.getNsStatus() : ExternalDomainNsStatusConstants.ABNORMAL;
        if (previousNs != newNs) {
            externalDomainCacheService.evictAfterNsStatusChange(domain.getId(), domain.getUserId(), domain.getDomain());
        }
    }

    public void refreshNsStatusById(Long domainId) {
        ExternalDomain domain = externalDomainMapper.selectById(domainId);
        if (domain != null) {
            refreshNsStatus(domain);
        }
    }

    public void refreshNsStatusManually(ExternalDomain domain) {
        long now = System.currentTimeMillis();
        Long lastRefresh = manualRefreshTimestamps.get(domain.getId());
        if (lastRefresh != null && now - lastRefresh < MANUAL_REFRESH_COOLDOWN_MS) {
            int remaining = (int) Math.ceil((MANUAL_REFRESH_COOLDOWN_MS - (now - lastRefresh)) / 1000.0);
            throw new BusinessException(429, "NS 刷新过于频繁，请 " + remaining + " 秒后再试");
        }
        manualRefreshTimestamps.put(domain.getId(), now);
        refreshNsStatus(domain);
    }

    public int getManualRefreshCooldownSeconds(Long domainId) {
        Long lastRefresh = manualRefreshTimestamps.get(domainId);
        if (lastRefresh == null) {
            return 0;
        }
        long elapsed = System.currentTimeMillis() - lastRefresh;
        if (elapsed >= MANUAL_REFRESH_COOLDOWN_MS) {
            manualRefreshTimestamps.remove(domainId, lastRefresh);
            return 0;
        }
        return (int) Math.ceil((MANUAL_REFRESH_COOLDOWN_MS - elapsed) / 1000.0);
    }

    private void handleNsBecameValid(ExternalDomain domain, int previousNs) {
        if (previousNs == ExternalDomainNsStatusConstants.NORMAL) {
            return;
        }
        externalDomainSyncService.ensureZoneSoaAndNsEnabled(domain);
        domain.setNsStatus(ExternalDomainNsStatusConstants.NORMAL);
        if (domain.getNsEverValid() == null || domain.getNsEverValid() != 1) {
            domain.setNsEverValid(1);
            domain.setVerifiedAt(java.time.LocalDateTime.now());
        }
        externalDomainMapper.updateById(domain);
        notificationService.notifyUserByTemplate(
                domain.getUserId(),
                "external_domain_activated",
                Map.of("domain", domain.getDomain()),
                "external_domain_activated"
        );
    }

    private void handleNsBecameInvalid(ExternalDomain domain, int previousNs, ExternalDomain nsNormalParent) {
        if (previousNs == ExternalDomainNsStatusConstants.NORMAL) {
            onNsBecameAbnormal(domain);
        }
        if (nsNormalParent != null) {
            externalDomainSyncService.disableZoneSoaAndRootNs(domain);
        }
        domain.setNsStatus(ExternalDomainNsStatusConstants.ABNORMAL);
        externalDomainMapper.updateById(domain);
    }

    private void onNsBecameAbnormal(ExternalDomain domain) {
        domain.setNsLastRemindAt(java.time.LocalDateTime.now());
        externalDomainMapper.updateById(domain);
        String parentWarning = buildParentDelegationWarning(domain);
        notificationService.notifyUserByTemplate(
                domain.getUserId(),
                "external_domain_ns_abnormal",
                Map.of("domain", domain.getDomain(), "parentWarning", parentWarning),
                "external_domain_ns_abnormal"
        );
    }

    public String buildParentDelegationWarning(ExternalDomain domain) {
        if (!ExternalDomainNameUtil.isThirdLevelOrHigher(domain.getDomain())) {
            return "";
        }
        String parentName = ExternalDomainNameUtil.getParentDomain(domain.getDomain());
        ExternalDomain parent = findDomainByName(parentName);
        if (parent != null && isParentNsNormal(parent)) {
            return "<p><strong>重要提醒：</strong>如果不再使用本站解析服务，请手动删除域名！由于所属父级域名在使用本站解析服务，如果不手动删除你的域名，可能会导致解析异常！即便 NS 不再指向本站！</p>";
        }
        return "";
    }

    private boolean checkParentDelegationNs(ExternalDomain parent, String childDomain, List<String> expectedNs) {
        String host = ExternalDomainNameUtil.getRelativeHostInParentZone(childDomain, parent.getDomain());
        if (host == null || "@".equals(host)) {
            return false;
        }
        List<ExternalDnsRecord> nsRecords = externalDnsRecordMapper.selectList(new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, parent.getId())
                .eq(ExternalDnsRecord::getHostRecord, host)
                .eq(ExternalDnsRecord::getRecordType, "NS")
                .eq(ExternalDnsRecord::getStatus, 1)
                .eq(ExternalDnsRecord::getDeleted, 0));
        for (ExternalDnsRecord record : nsRecords) {
            List<String> values = List.of(record.getRecordValue());
            if (DnsLookupUtil.nsMatchesExpected(values, expectedNs)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 父级域名存在且 NS 状态正常（不判断禁止操作/冻结/封禁等域名状态）
     */
    private ExternalDomain getNsNormalParent(ExternalDomain domain) {
        if (!ExternalDomainNameUtil.isThirdLevelOrHigher(domain.getDomain())) {
            return null;
        }
        String parentName = ExternalDomainNameUtil.getParentDomain(domain.getDomain());
        ExternalDomain parent = findDomainByName(parentName);
        if (parent != null && isParentNsNormal(parent)) {
            return parent;
        }
        return null;
    }

    private ExternalDomain findDomainByName(String domain) {
        if (domain == null || domain.isBlank()) {
            return null;
        }
        return externalDomainMapper.selectOne(new LambdaQueryWrapper<ExternalDomain>()
                .eq(ExternalDomain::getDomain, ExternalDomainNameUtil.normalizeDomain(domain)));
    }

    private boolean isParentNsNormal(ExternalDomain parent) {
        return parent.getNsStatus() != null && parent.getNsStatus() == ExternalDomainNsStatusConstants.NORMAL;
    }

    public boolean requiresParentNsDelegation(String domain) {
        if (!ExternalDomainNameUtil.isThirdLevelOrHigher(domain)) {
            return false;
        }
        String parentName = ExternalDomainNameUtil.getParentDomain(domain);
        ExternalDomain parent = findDomainByName(parentName);
        return parent != null && isParentNsNormal(parent);
    }
}
