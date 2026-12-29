package com.dnsneko.backend.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * PowerDNS 地理线路工具：线路解析、条件构建与 LUA 脚本生成。
 * <p>
 * 线路值格式：default / continent:AS / country:CN / region:CN-BJ / city:beijing / asn:4134
 */
public final class PowerDnsGeoLineUtil {

    private static final Pattern CONTINENT_LINE = Pattern.compile("^continent:([A-Za-z]{2})$");
    private static final Pattern COUNTRY_LINE = Pattern.compile("^country:([A-Za-z]{2})$");
    private static final Pattern REGION_LINE = Pattern.compile("^region:([A-Za-z]{2})-([A-Za-z0-9]+)$");
    private static final Pattern CITY_LINE = Pattern.compile("^city:([a-z0-9\\-_]+)$");
    private static final Pattern ASN_LINE = Pattern.compile("^asn:(\\d+)$");

    private PowerDnsGeoLineUtil() {
    }

    public static boolean isDefaultLine(String line) {
        return line == null || line.isBlank() || "default".equalsIgnoreCase(line.trim());
    }

    public static boolean isGeoLine(String line) {
        if (line == null || line.isBlank()) {
            return false;
        }
        String trimmed = line.trim();
        return CONTINENT_LINE.matcher(trimmed).matches()
                || COUNTRY_LINE.matcher(trimmed).matches()
                || REGION_LINE.matcher(trimmed).matches()
                || CITY_LINE.matcher(trimmed).matches()
                || ASN_LINE.matcher(trimmed).matches();
    }

    public static boolean isSupportedGeoRecordType(String type) {
        if (type == null) {
            return false;
        }
        String upper = type.toUpperCase(Locale.ROOT);
        return !"ALIAS".equals(upper) && !"E-ALIAS".equals(upper);
    }

    public static boolean isGeoUpstreamId(String upstreamId) {
        return upstreamId != null && upstreamId.contains("|LUA|GEO|");
    }

    public static String buildGeoUpstreamId(String fullName, String logicalType) {
        return fullName + "|LUA|GEO|" + logicalType.toUpperCase(Locale.ROOT);
    }

    public static String extractLogicalTypeFromGeoUpstreamId(String upstreamId) {
        if (upstreamId == null || upstreamId.isBlank()) {
            return "";
        }
        int marker = upstreamId.indexOf("|LUA|GEO|");
        if (marker < 0) {
            return "";
        }
        return upstreamId.substring(marker + "|LUA|GEO|".length()).trim().toUpperCase(Locale.ROOT);
    }

    public static void validateGeoLine(String line) {
        if (isDefaultLine(line)) {
            return;
        }
        if (!isGeoLine(line)) {
            throw new IllegalArgumentException("无效的解析线路: " + line);
        }
    }

    /**
     * 判断同主机+类型的一组记录是否需要地理分流 LUA。
     * 仅存在默认线路时不分流；存在任意非默认线路时需分流。
     */
    public static boolean needsGeoRouting(List<GeoRouteEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return false;
        }
        List<GeoRouteEntry> enabled = entries.stream().filter(GeoRouteEntry::enabled).toList();
        if (enabled.isEmpty()) {
            return false;
        }
        return enabled.stream().anyMatch(entry -> !isDefaultLine(entry.line()));
    }

    /**
     * 判断是否可退化为普通单记录（无 LUA）。
     */
    public static boolean canUsePlainSingleRecord(List<GeoRouteEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return false;
        }
        List<GeoRouteEntry> enabled = entries.stream().filter(GeoRouteEntry::enabled).toList();
        if (enabled.size() != 1) {
            return false;
        }
        GeoRouteEntry only = enabled.get(0);
        return isDefaultLine(only.line()) && !only.recordSet() && only.values().size() == 1;
    }

    /**
     * 判断是否可退化为普通记录集 LUA（无地理分流）。
     */
    public static boolean canUsePlainRecordSet(List<GeoRouteEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return false;
        }
        List<GeoRouteEntry> enabled = entries.stream().filter(GeoRouteEntry::enabled).toList();
        if (enabled.size() != 1) {
            return false;
        }
        GeoRouteEntry only = enabled.get(0);
        return isDefaultLine(only.line()) && only.recordSet();
    }

    /**
     * 判断是否可合并为默认线路负载均衡 LUA（多条 default 单值记录，无地理分流）。
     */
    public static boolean canUseMergedDefaultLoadBalance(List<GeoRouteEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return false;
        }
        List<GeoRouteEntry> enabled = entries.stream().filter(GeoRouteEntry::enabled).toList();
        if (enabled.size() < 2) {
            return false;
        }
        return enabled.stream().allMatch(entry ->
                isDefaultLine(entry.line()) && !entry.recordSet() && entry.values().size() == 1);
    }

    /**
     * 同 default 线路下同时存在单记录与记录集时，生成复合 return { '单值', pickrandom({...}) } LUA。
     */
    public static boolean canUseCompositeDefaultLineReturn(List<GeoRouteEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return false;
        }
        List<GeoRouteEntry> enabled = entries.stream().filter(GeoRouteEntry::enabled).toList();
        if (enabled.size() < 2) {
            return false;
        }
        if (!enabled.stream().allMatch(entry -> isDefaultLine(entry.line()))) {
            return false;
        }
        boolean hasRecordSet = enabled.stream().anyMatch(GeoRouteEntry::recordSet);
        boolean hasSingle = enabled.stream().anyMatch(entry -> !entry.recordSet());
        return hasRecordSet && hasSingle;
    }

    public static String buildCompositeDefaultLuaContent(String logicalType, List<GeoRouteEntry> entries) {
        List<GeoRouteEntry> enabled = entries.stream()
                .filter(GeoRouteEntry::enabled)
                .filter(entry -> isDefaultLine(entry.line()))
                .toList();
        if (enabled.isEmpty()) {
            throw new IllegalArgumentException("没有启用的 default 线路记录可用于复合 LUA");
        }
        validateLineGroup(enabled);
        String script = ";return " + buildReturnExpression(logicalType, enabled);
        return PowerDnsLuaUtil.wrapTypedLuaScript(logicalType, script);
    }

    /**
     * 将多条 default 单值记录合并为虚拟记录集条目，供 LUA 返回全部值。
     * MX 会把独立的 priority 字段写入「优先级 域名」值，避免 LUA 丢失优先级。
     */
    public static GeoRouteEntry mergeDefaultLineSingles(String logicalType, List<GeoRouteEntry> entries) {
        List<GeoRouteEntry> enabled = entries.stream().filter(GeoRouteEntry::enabled).toList();
        List<String> values = new ArrayList<>();
        for (GeoRouteEntry entry : enabled) {
            String raw = entry.values().get(0);
            if ("MX".equalsIgnoreCase(logicalType)) {
                values.add(PowerDnsLuaUtil.ensureMxValueWithPriority(raw, entry.priority()));
            } else {
                values.add(raw);
            }
        }
        GeoRouteEntry first = enabled.get(0);
        Integer ttl = enabled.stream()
                .map(GeoRouteEntry::ttl)
                .filter(Objects::nonNull)
                .min(Integer::compareTo)
                .orElse(first.ttl());
        String loadBalance = resolveUnanimousLoadBalance(enabled);
        boolean healthCheckEnabled = false;
        Integer healthCheckPort = null;
        if (enabled.stream().allMatch(GeoRouteEntry::healthCheckEnabled)) {
            Integer unanimousPort = enabled.get(0).healthCheckPort();
            if (unanimousPort != null
                    && enabled.stream().allMatch(entry -> Objects.equals(unanimousPort, entry.healthCheckPort()))) {
                healthCheckEnabled = true;
                healthCheckPort = unanimousPort;
            }
        }
        return new GeoRouteEntry(
                "default",
                true,
                values,
                loadBalance,
                healthCheckEnabled,
                healthCheckPort,
                true,
                first.priority(),
                ttl
        );
    }

    private static String resolveUnanimousLoadBalance(List<GeoRouteEntry> enabled) {
        String agreed = null;
        for (GeoRouteEntry entry : enabled) {
            String mode = PowerDnsLuaUtil.normalizeLoadBalance(entry.loadBalance());
            if (agreed == null) {
                agreed = mode;
            } else if (!agreed.equals(mode)) {
                return "default";
            }
        }
        return agreed != null ? agreed : "default";
    }

    public static String buildGeoLuaContent(String logicalType, List<GeoRouteEntry> entries) {
        List<GeoRouteEntry> enabled = entries.stream()
                .filter(GeoRouteEntry::enabled)
                .toList();
        if (enabled.isEmpty()) {
            throw new IllegalArgumentException("没有启用的解析记录可用于地理分流");
        }

        Map<String, List<GeoRouteEntry>> byLine = groupEntriesByLine(enabled);

        List<List<GeoRouteEntry>> geoLineGroups = new ArrayList<>();
        List<GeoRouteEntry> defaultLineEntries = null;
        for (Map.Entry<String, List<GeoRouteEntry>> lineGroup : byLine.entrySet()) {
            if ("default".equals(lineGroup.getKey())) {
                defaultLineEntries = lineGroup.getValue();
            } else {
                geoLineGroups.add(lineGroup.getValue());
            }
        }
        geoLineGroups.sort(Comparator.comparingInt(group -> lineSpecificityOrder(group.get(0).line())));

        StringBuilder script = new StringBuilder(";");
        for (int i = 0; i < geoLineGroups.size(); i++) {
            List<GeoRouteEntry> group = geoLineGroups.get(i);
            script.append(i == 0 ? "if " : "elseif ")
                    .append(buildLineCondition(group.get(0).line()))
                    .append(" then return ")
                    .append(buildReturnExpression(logicalType, group));
        }
        if (defaultLineEntries != null && !defaultLineEntries.isEmpty()) {
            if (!geoLineGroups.isEmpty()) {
                script.append(" else return ").append(buildReturnExpression(logicalType, defaultLineEntries));
            } else {
                script.append("return ").append(buildReturnExpression(logicalType, defaultLineEntries));
            }
        }
        script.append(" end");

        return PowerDnsLuaUtil.wrapTypedLuaScript(logicalType, script.toString());
    }

    public static String buildLineCondition(String line) {
        validateGeoLine(line);
        if (isDefaultLine(line)) {
            throw new IllegalArgumentException("默认线路不能作为地理条件");
        }
        if (line.startsWith("continent:")) {
            String code = line.substring("continent:".length()).toUpperCase(Locale.ROOT);
            return "continent('" + escapeLuaString(code) + "')";
        }
        if (line.startsWith("country:")) {
            String code = line.substring("country:".length()).toUpperCase(Locale.ROOT);
            return "country('" + escapeLuaString(code) + "')";
        }
        if (line.startsWith("region:")) {
            String body = line.substring("region:".length());
            int dash = body.indexOf('-');
            if (dash <= 0 || dash >= body.length() - 1) {
                throw new IllegalArgumentException("无效的区域线路: " + line);
            }
            String country = body.substring(0, dash).toUpperCase(Locale.ROOT);
            String region = body.substring(dash + 1).toUpperCase(Locale.ROOT);
            return "(country('" + escapeLuaString(country) + "') and region('" + escapeLuaString(region) + "'))";
        }
        if (line.startsWith("city:")) {
            String city = line.substring("city:".length()).toLowerCase(Locale.ROOT);
            return "geoiplookup(bestwho:toString(), GeoIPQueryAttribute.City) == '"
                    + escapeLuaString(city) + "'";
        }
        if (line.startsWith("asn:")) {
            String asn = line.substring("asn:".length());
            return "asnum(" + asn + ")";
        }
        throw new IllegalArgumentException("无效的解析线路: " + line);
    }

    public static String buildReturnExpression(String logicalType, GeoRouteEntry entry) {
        if (entry.recordSet()) {
            return extractInnerScript(PowerDnsLuaUtil.buildLuaContent(
                    logicalType,
                    entry.values(),
                    entry.loadBalance(),
                    entry.healthCheckEnabled(),
                    entry.healthCheckPort()
            ));
        }
        if (entry.values().size() == 1) {
            return formatSingleValue(logicalType, entry.values().get(0), entry.priority());
        }
        String arrayBody = entry.values().stream()
                .map(v -> formatSingleValue(logicalType, v, entry.priority()))
                .reduce((a, b) -> a + "," + b)
                .orElse("");
        return "{" + arrayBody + "}";
    }

    /**
     * 同线路多条记录：单值固定写入数组，记录集保留 pickrandom/pickhashed/ifportup 等内层表达式。
     */
    public static String buildReturnExpression(String logicalType, List<GeoRouteEntry> lineEntries) {
        validateLineGroup(lineEntries);
        List<GeoRouteEntry> active = lineEntries.stream().filter(GeoRouteEntry::enabled).toList();
        if (active.isEmpty()) {
            throw new IllegalArgumentException("没有启用的解析记录可用于生成返回表达式");
        }
        if (active.size() == 1) {
            return buildReturnExpression(logicalType, active.get(0));
        }
        List<String> parts = new ArrayList<>();
        for (GeoRouteEntry entry : active) {
            if (entry.recordSet()) {
                parts.add(extractInnerScript(PowerDnsLuaUtil.buildLuaContent(
                        logicalType,
                        entry.values(),
                        entry.loadBalance(),
                        entry.healthCheckEnabled(),
                        entry.healthCheckPort()
                )));
            } else {
                for (String value : entry.values()) {
                    parts.add(formatSingleValue(logicalType, value, entry.priority()));
                }
            }
        }
        return "{" + String.join(",", parts) + "}";
    }

    /**
     * 按线路分组并校验；单记录与记录集保持独立，供复合 LUA 生成。
     */
    public static List<GeoRouteEntry> mergeRecordSetWithSingles(List<GeoRouteEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return List.of();
        }
        List<GeoRouteEntry> result = new ArrayList<>();
        for (List<GeoRouteEntry> group : groupEntriesByLine(entries).values()) {
            validateLineGroup(group);
            result.addAll(group);
        }
        return result;
    }

    private static Map<String, List<GeoRouteEntry>> groupEntriesByLine(List<GeoRouteEntry> entries) {
        Map<String, List<GeoRouteEntry>> byLine = new LinkedHashMap<>();
        for (GeoRouteEntry entry : entries) {
            byLine.computeIfAbsent(normalizeLineKey(entry.line()), key -> new ArrayList<>()).add(entry);
        }
        return byLine;
    }

    private static void validateLineGroup(List<GeoRouteEntry> lineEntries) {
        long recordSetCount = lineEntries.stream().filter(GeoRouteEntry::recordSet).count();
        if (recordSetCount > 1) {
            throw new IllegalArgumentException("同一线路不能同时存在多个记录集");
        }
    }

    /**
     * 线路优先级：数值越小越优先匹配（更具体的条件排在前面）。
     */
    static int lineSpecificityOrder(String line) {
        if (line == null) {
            return 99;
        }
        if (line.startsWith("region:")) {
            return 1;
        }
        if (line.startsWith("city:")) {
            return 2;
        }
        if (line.startsWith("country:")) {
            return 3;
        }
        if (line.startsWith("asn:")) {
            return 4;
        }
        if (line.startsWith("continent:")) {
            return 5;
        }
        return 99;
    }

    private static String normalizeLineKey(String line) {
        if (isDefaultLine(line)) {
            return "default";
        }
        if (line.startsWith("continent:")) {
            return "continent:" + line.substring("continent:".length()).toUpperCase(Locale.ROOT);
        }
        if (line.startsWith("country:")) {
            return "country:" + line.substring("country:".length()).toUpperCase(Locale.ROOT);
        }
        if (line.startsWith("region:")) {
            String body = line.substring("region:".length());
            int dash = body.indexOf('-');
            if (dash > 0) {
                return "region:"
                        + body.substring(0, dash).toUpperCase(Locale.ROOT)
                        + "-"
                        + body.substring(dash + 1).toUpperCase(Locale.ROOT);
            }
        }
        if (line.startsWith("city:")) {
            return "city:" + line.substring("city:".length()).toLowerCase(Locale.ROOT);
        }
        return line.trim();
    }

    private static String extractInnerScript(String luaContent) {
        PowerDnsLuaUtil.ParsedLuaRecord parsed = PowerDnsLuaUtil.parseLuaContent(luaContent);
        if (parsed == null) {
            throw new IllegalArgumentException("无法解析 LUA 记录内容");
        }
        String mode = parsed.loadBalance();
        List<String> formatted = new ArrayList<>();
        for (String raw : parsed.values()) {
            formatted.add(formatSingleValue(parsed.logicalType(), raw, null));
        }
        String arrayBody = String.join(",", formatted);
        String arrayExpr = "{" + arrayBody + "}";
        if (parsed.healthCheckEnabled()) {
            String selector = switch (mode) {
                case "random" -> "random";
                case "hashed" -> "hashed";
                default -> "all";
            };
            return "ifportup(" + parsed.healthCheckPort() + ", " + arrayExpr + ", {selector='" + selector + "'})";
        }
        return switch (mode) {
            case "random" -> "pickrandom(" + arrayExpr + ")";
            case "hashed" -> "pickhashed(" + arrayExpr + ")";
            default -> arrayExpr;
        };
    }

    private static String formatSingleValue(String logicalType, String value, Integer priority) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("记录值不能为空");
        }
        if ("HINFO".equalsIgnoreCase(logicalType)) {
            return formatHinfoLuaReturn(trimmed);
        }
        // MX/SRV 等完整 RDATA 必须作为单条引号字符串返回，例如 '10 mx.example.com'
        return PowerDnsLuaUtil.formatLuaReturnAtom(logicalType, trimmed, priority);
    }

    private static String formatHinfoLuaReturn(String value) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("^\"([^\"]*)\"\\s+\"([^\"]*)\"$")
                .matcher(value);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("HINFO 记录值格式必须为两个引号字符串，例如 \"INTEL-386\" \"Windows\"");
        }
        String cpu = escapeLuaString(matcher.group(1));
        String os = escapeLuaString(matcher.group(2));
        return "'\"" + cpu + "\" \"" + os + "\"'";
    }

    private static String escapeLuaString(String value) {
        return value.replace("\\", "\\\\").replace("'", "\\'");
    }

    public record GeoRouteEntry(
            String line,
            boolean recordSet,
            List<String> values,
            String loadBalance,
            boolean healthCheckEnabled,
            Integer healthCheckPort,
            boolean enabled,
            Integer priority,
            Integer ttl
    ) {
    }
}
