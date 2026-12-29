package com.dnsneko.backend.service;

import com.dnsneko.backend.enums.ExternalDomainDnsQueryProvider;
import com.dnsneko.backend.util.DnsLookupUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalDomainDnsLookupService {

    public enum NsLookupOutcome {
        MATCH,
        NO_MATCH,
        ALL_QUERIES_FAILED
    }

    private enum NsAttemptResult {
        MATCH,
        NO_MATCH,
        FAILED
    }

    private final SystemConfigService systemConfigService;

    /**
     * 查询 NS 是否指向预期：首选接口最多查 2 次，仍失败或无有效 NS 时再用备选接口查 1 次。
     * 三次中任意一次查到匹配的 NS 即视为正常。
     */
    public boolean lookupNsMatchesExpected(String domain, List<String> expectedNs) {
        return lookupNsOutcome(domain, expectedNs) == NsLookupOutcome.MATCH;
    }

    /**
     * 查询 NS 指向结果，区分「不匹配」与「全部查询接口连接失败」。
     */
    public NsLookupOutcome lookupNsOutcome(String domain, List<String> expectedNs) {
        if (expectedNs == null || expectedNs.isEmpty()) {
            return NsLookupOutcome.NO_MATCH;
        }
        var primary = systemConfigService.getExternalDomainDnsQueryPrimary();
        var fallback = systemConfigService.getExternalDomainDnsQueryFallback();
        boolean anyQuerySucceeded = false;

        for (int attempt = 1; attempt <= 2; attempt++) {
            NsAttemptResult attemptResult = tryNsLookup(primary, domain, expectedNs);
            if (attemptResult == NsAttemptResult.MATCH) {
                return NsLookupOutcome.MATCH;
            }
            if (attemptResult == NsAttemptResult.NO_MATCH) {
                anyQuerySucceeded = true;
            }
            log.info("DNS NS lookup attempt {} via {} failed or no matching NS for {}",
                    attempt, primary.getCode(), domain);
        }

        if (fallback.isEnabled() && fallback != primary) {
            log.info("DNS NS lookup retrying with fallback {} for {}", fallback.getCode(), domain);
            NsAttemptResult fallbackResult = tryNsLookup(fallback, domain, expectedNs);
            if (fallbackResult == NsAttemptResult.MATCH) {
                return NsLookupOutcome.MATCH;
            }
            if (fallbackResult == NsAttemptResult.NO_MATCH) {
                anyQuerySucceeded = true;
            }
            log.warn("DNS NS lookup fallback also failed or no matching NS for {}", domain);
        }

        return anyQuerySucceeded ? NsLookupOutcome.NO_MATCH : NsLookupOutcome.ALL_QUERIES_FAILED;
    }

    public List<String> lookupTxtRecords(String fqdn) {
        return lookupWithFallback(fqdn, DnsLookupUtil.RecordKind.TXT);
    }

    private NsAttemptResult tryNsLookup(ExternalDomainDnsQueryProvider provider, String domain, List<String> expectedNs) {
        DnsLookupUtil.LookupResult result = DnsLookupUtil.lookup(provider, DnsLookupUtil.RecordKind.NS, domain);
        if (!result.success()) {
            return NsAttemptResult.FAILED;
        }
        if (DnsLookupUtil.nsMatchesExpected(result.values(), expectedNs)) {
            return NsAttemptResult.MATCH;
        }
        return NsAttemptResult.NO_MATCH;
    }

    private List<String> lookupWithFallback(String name, DnsLookupUtil.RecordKind kind) {
        var primary = systemConfigService.getExternalDomainDnsQueryPrimary();
        var fallback = systemConfigService.getExternalDomainDnsQueryFallback();

        DnsLookupUtil.LookupResult primaryResult = DnsLookupUtil.lookup(primary, kind, name);
        if (primaryResult.success()) {
            return primaryResult.values();
        }

        if (fallback.isEnabled() && fallback != primary) {
            log.info("DNS {} lookup failed via {}, retrying with fallback {} for {}",
                    kind, primary.getCode(), fallback.getCode(), name);
            DnsLookupUtil.LookupResult fallbackResult = DnsLookupUtil.lookup(fallback, kind, name);
            if (fallbackResult.success()) {
                return fallbackResult.values();
            }
            log.warn("DNS {} lookup fallback also failed for {}: {}", kind, name, fallbackResult.errorMessage());
        }

        return List.of();
    }
}
