package com.dnsneko.backend.util;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * E-ALIAS 记录工具：类型判断、上游 ID、IP 列表序列化。
 */
public final class EAliasUtil {

    public static final String RECORD_TYPE = "E-ALIAS";
    public static final String ALIAS_RECORD_TYPE = "ALIAS";

    private EAliasUtil() {
    }

    public static boolean isAliasType(String type) {
        return type != null && ALIAS_RECORD_TYPE.equalsIgnoreCase(type.trim());
    }

    public static boolean isAliasFamilyType(String type) {
        return isEAliasType(type) || isAliasType(type);
    }

    public static java.util.List<String> aliasFamilyTypes() {
        return java.util.List.of(ALIAS_RECORD_TYPE, RECORD_TYPE);
    }

    public static boolean isEAliasType(String type) {
        return type != null && RECORD_TYPE.equalsIgnoreCase(type.trim());
    }

    public static boolean isEAliasUpstreamId(String upstreamRecordId) {
        return upstreamRecordId != null && upstreamRecordId.contains("|E-ALIAS|");
    }

    public static String buildUpstreamRecordId(String fullName, String targetDomain) {
        String normalizedTarget = ExternalDomainNameUtil.normalizeDomain(targetDomain);
        if (normalizedTarget.endsWith(".")) {
            normalizedTarget = normalizedTarget.substring(0, normalizedTarget.length() - 1);
        }
        return fullName + "|E-ALIAS|" + normalizedTarget;
    }

    public static String extractTargetFromUpstreamId(String upstreamRecordId) {
        if (!isEAliasUpstreamId(upstreamRecordId)) {
            return null;
        }
        int idx = upstreamRecordId.indexOf("|E-ALIAS|");
        return upstreamRecordId.substring(idx + "|E-ALIAS|".length());
    }

    public static String extractFullNameFromUpstreamId(String upstreamRecordId) {
        if (upstreamRecordId == null || !upstreamRecordId.contains("|")) {
            return null;
        }
        return upstreamRecordId.split("\\|", 2)[0];
    }

    public static boolean sameUpstreamLocation(String previousUpstreamId, String newUpstreamId) {
        String previousFullName = extractFullNameFromUpstreamId(previousUpstreamId);
        String newFullName = extractFullNameFromUpstreamId(newUpstreamId);
        if (previousFullName == null || newFullName == null) {
            return false;
        }
        return previousFullName.equalsIgnoreCase(newFullName);
    }

    public static String joinIps(List<String> ips) {
        if (ips == null || ips.isEmpty()) {
            return null;
        }
        return String.join(",", ips);
    }

    public static List<String> splitIps(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                values.add(trimmed);
            }
        }
        return values;
    }

    public static boolean ipsChanged(List<String> previous, List<String> current) {
        return !normalizeIpSet(previous).equals(normalizeIpSet(current));
    }

    private static Set<String> normalizeIpSet(List<String> ips) {
        Set<String> normalized = new LinkedHashSet<>();
        if (ips == null) {
            return normalized;
        }
        for (String ip : ips) {
            if (ip != null && !ip.isBlank()) {
                normalized.add(ip.trim().toLowerCase(Locale.ROOT));
            }
        }
        return normalized;
    }
}
