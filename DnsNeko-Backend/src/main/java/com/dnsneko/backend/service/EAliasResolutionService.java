package com.dnsneko.backend.service;

import com.dnsneko.backend.enums.ExternalDomainDnsQueryProvider;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.util.DnsLookupUtil;
import com.dnsneko.backend.util.ExternalDomainNameUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class EAliasResolutionService {

    private final SystemConfigService systemConfigService;

    public record ResolvedAddresses(List<String> ipv4, List<String> ipv6) {
        public boolean isEmpty() {
            return (ipv4 == null || ipv4.isEmpty()) && (ipv6 == null || ipv6.isEmpty());
        }
    }

    public ResolvedAddresses resolveTarget(String targetDomain) {
        String normalized = normalizeTargetDomain(targetDomain);
        ExternalDomainDnsQueryProvider primary = systemConfigService.getEAliasDnsQueryPrimary();
        ExternalDomainDnsQueryProvider fallback = systemConfigService.getEAliasDnsQueryFallback();

        List<String> ipv4 = lookupWithFallback(primary, fallback, DnsLookupUtil.RecordKind.A, normalized);
        List<String> ipv6 = lookupWithFallback(primary, fallback, DnsLookupUtil.RecordKind.AAAA, normalized);
        return new ResolvedAddresses(ipv4, ipv6);
    }

    public ResolvedAddresses resolveTargetOrThrow(String targetDomain) {
        ResolvedAddresses resolved = resolveTarget(targetDomain);
        if (resolved.isEmpty()) {
            throw new BusinessException(400, "无法解析 E-ALIAS 目标域名 " + targetDomain + " 的 A/AAAA 记录");
        }
        return resolved;
    }

    /**
     * 首选接口查询；失败或无结果时再查一次（备选接口，或未配置备选时重查首选）。总计最多两次查询。
     */
    private List<String> lookupWithFallback(ExternalDomainDnsQueryProvider primary,
                                            ExternalDomainDnsQueryProvider fallback,
                                            DnsLookupUtil.RecordKind kind,
                                            String name) {
        DnsLookupUtil.LookupResult first = DnsLookupUtil.lookup(primary, kind, name);
        if (first.success() && hasValues(first)) {
            return distinctValues(first.values());
        }

        ExternalDomainDnsQueryProvider second = resolveSecondProvider(primary, fallback);
        DnsLookupUtil.LookupResult secondResult = DnsLookupUtil.lookup(second, kind, name);
        if (!secondResult.success()) {
            log.warn("[E-ALIAS] {} lookup failed for {} (primary={}, second={}): first={}, second={}",
                    kind.name(), name, primary.getCode(), second.getCode(),
                    first.errorMessage(), secondResult.errorMessage());
            return List.of();
        }
        return distinctValues(secondResult.values());
    }

    private ExternalDomainDnsQueryProvider resolveSecondProvider(ExternalDomainDnsQueryProvider primary,
                                                                   ExternalDomainDnsQueryProvider fallback) {
        if (fallback != null && fallback.isEnabled() && fallback != primary) {
            return fallback;
        }
        return primary;
    }

    private boolean hasValues(DnsLookupUtil.LookupResult result) {
        return result.values() != null && !result.values().isEmpty();
    }

    private List<String> distinctValues(List<String> values) {
        Set<String> distinct = new LinkedHashSet<>();
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                distinct.add(value.trim());
            }
        }
        return new ArrayList<>(distinct);
    }

    private String normalizeTargetDomain(String targetDomain) {
        String normalized = ExternalDomainNameUtil.normalizeDomain(targetDomain);
        if (normalized.endsWith(".")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }
}
