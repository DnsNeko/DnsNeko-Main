package com.dnsneko.backend.util;

import java.net.IDN;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ExternalDomainNameUtil {

    private ExternalDomainNameUtil() {
    }

    public static String normalizeDomain(String domain) {
        if (domain == null) {
            return "";
        }
        String trimmed = domain.trim().toLowerCase(Locale.ROOT);
        if (trimmed.endsWith(".")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        try {
            return IDN.toASCII(trimmed).toLowerCase(Locale.ROOT);
        } catch (Exception e) {
            return trimmed;
        }
    }

    public static int getLabelCount(String domain) {
        String normalized = normalizeDomain(domain);
        if (normalized.isEmpty()) {
            return 0;
        }
        return normalized.split("\\.", -1).length;
    }

    public static boolean isThirdLevelOrHigher(String domain) {
        return getLabelCount(domain) >= 3;
    }

    public static String getParentDomain(String domain) {
        String normalized = normalizeDomain(domain);
        int idx = normalized.indexOf('.');
        if (idx <= 0 || idx >= normalized.length() - 1) {
            return null;
        }
        return normalized.substring(idx + 1);
    }

    public static String getRelativeHostInParentZone(String childDomain, String parentDomain) {
        String child = normalizeDomain(childDomain);
        String parent = normalizeDomain(parentDomain);
        if (!child.endsWith("." + parent) && !child.equals(parent)) {
            return null;
        }
        if (child.equals(parent)) {
            return "@";
        }
        String prefix = child.substring(0, child.length() - parent.length() - 1);
        return prefix.isEmpty() ? "@" : prefix;
    }

    public static String buildVerifyHostFqdn(String domain) {
        return "_neko_verify." + normalizeDomain(domain);
    }

    public static List<String> parseNsServers(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        String[] parts = raw.split("[,\n\r]+");
        List<String> result = new ArrayList<>();
        for (String part : parts) {
            String ns = normalizeDomain(part);
            if (!ns.isEmpty()) {
                result.add(ns);
            }
        }
        return result;
    }

    public static boolean isSubdomainOf(String child, String parent) {
        String c = normalizeDomain(child);
        String p = normalizeDomain(parent);
        return c.equals(p) || c.endsWith("." + p);
    }
}
