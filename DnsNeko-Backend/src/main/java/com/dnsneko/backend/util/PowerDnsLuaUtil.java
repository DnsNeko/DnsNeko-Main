package com.dnsneko.backend.util;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * PowerDNS LUA 记录集工具：构建与解析多值 LUA 记录内容。
 */
public final class PowerDnsLuaUtil {

    private static final List<String> RECORD_SET_TYPES = List.of("A", "AAAA", "TXT", "MX", "SRV");

    private static final Pattern LUA_CONTENT = Pattern.compile(
            "^([A-Za-z][A-Za-z0-9-]*?)\\s+\"(.*)\"\\s*$",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern IFPORTUP = Pattern.compile(
            "^ifportup\\(\\s*(\\d+)\\s*,\\s*(\\{.*\\})\\s*,\\s*\\{\\s*selector\\s*=\\s*'([^']+)'\\s*\\}\\s*\\)$",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private PowerDnsLuaUtil() {
    }

    public static boolean isRecordSetType(String type) {
        return type != null && RECORD_SET_TYPES.contains(type.toUpperCase(Locale.ROOT));
    }

    public static boolean supportsHealthCheck(String type) {
        return "A".equalsIgnoreCase(type) || "AAAA".equalsIgnoreCase(type);
    }

    public static String normalizeLoadBalance(String loadBalance) {
        if (loadBalance == null || loadBalance.isBlank()) {
            return "default";
        }
        return switch (loadBalance.trim().toLowerCase(Locale.ROOT)) {
            case "pickrandom", "random" -> "random";
            case "hashed", "pickhashed" -> "hashed";
            case "shuffle" -> "default";
            default -> "default";
        };
    }

    public static List<String> splitMultiValues(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (String line : raw.split("[\\r\\n]+")) {
            if (line.contains(",")) {
                for (String part : line.split(",")) {
                    String trimmed = part.trim();
                    if (!trimmed.isEmpty()) {
                        values.add(trimmed);
                    }
                }
            } else {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) {
                    values.add(trimmed);
                }
            }
        }
        return values;
    }

    public static String joinDisplayValues(List<String> values) {
        return String.join(",", values);
    }

    public static String buildLuaContent(String logicalType, List<String> rawValues, String loadBalance,
                                         boolean healthCheckEnabled, Integer healthCheckPort) {
        List<String> prepared = prepareRawValues(logicalType, rawValues);
        List<String> formatted = formatValuesForLua(logicalType, prepared);
        String arrayBody = formatted.stream()
                .map(PowerDnsLuaUtil::luaQuote)
                .reduce((a, b) -> a + "," + b)
                .orElse("");
        String arrayExpr = "{" + arrayBody + "}";

        String mode = normalizeLoadBalance(loadBalance);
        String inner;
        if (healthCheckEnabled) {
            if (healthCheckPort == null || healthCheckPort < 1 || healthCheckPort > 65535) {
                throw new IllegalArgumentException("健康检查端口无效");
            }
            String selector = selectorForMode(mode);
            inner = "ifportup(" + healthCheckPort + ", " + arrayExpr + ", {selector='" + selector + "'})";
        } else {
            inner = switch (mode) {
                case "random" -> "pickrandom(" + arrayExpr + ")";
                case "hashed" -> "pickhashed(" + arrayExpr + ")";
                default -> ";return " + arrayExpr;
            };
        }

        return wrapTypedLuaScript(logicalType.toUpperCase(Locale.ROOT), inner);
    }

    /**
     * 生成单个 LUA 返回原子（已加引号）。MX/SRV 的完整 RDATA（含优先级等）必须作为一条字符串返回。
     */
    public static String formatLuaReturnAtom(String logicalType, String rawValue, Integer priority) {
        String prepared = prepareRawValue(logicalType, rawValue, priority);
        List<String> formatted = formatValuesForLua(logicalType, List.of(prepared));
        if (formatted.isEmpty()) {
            throw new IllegalArgumentException("记录值不能为空");
        }
        return luaQuote(formatted.get(0));
    }

    /**
     * 将 MX 单记录的独立 priority 字段合并为「优先级 域名」显示/LUA 值。
     */
    public static String ensureMxValueWithPriority(String value, Integer priority) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("MX 记录值不能为空");
        }
        String[] parts = trimmed.split("\\s+", 2);
        if (parts.length == 2 && isUnsigned16Token(parts[0])) {
            return parts[0] + " " + stripTrailingDot(parts[1]);
        }
        if (priority == null || priority < 0 || priority > 65535) {
            throw new IllegalArgumentException("MX 记录缺少有效优先级");
        }
        return priority + " " + stripTrailingDot(trimmed);
    }

    private static List<String> prepareRawValues(String logicalType, List<String> rawValues) {
        if (rawValues == null || rawValues.isEmpty()) {
            return List.of();
        }
        List<String> prepared = new ArrayList<>();
        for (String raw : rawValues) {
            prepared.add(prepareRawValue(logicalType, raw, null));
        }
        return prepared;
    }

    private static String prepareRawValue(String logicalType, String rawValue, Integer priority) {
        String trimmed = rawValue == null ? "" : rawValue.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("记录值不能为空");
        }
        if ("MX".equalsIgnoreCase(logicalType)) {
            return ensureMxValueWithPriority(trimmed, priority);
        }
        return trimmed;
    }

    private static boolean isUnsigned16Token(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            int value = Integer.parseInt(token.trim());
            return value >= 0 && value <= 65535;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    /**
     * 将 LUA 脚本包装为 PowerDNS 记录内容（TYPE "script"），并对脚本内双引号转义。
     */
    public static String wrapTypedLuaScript(String logicalType, String script) {
        return logicalType.toUpperCase(Locale.ROOT) + " \"" + escapeLuaRecordScript(script) + "\"";
    }

    public static String escapeLuaRecordScript(String script) {
        if (script == null) {
            return "";
        }
        return script.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String selectorForMode(String mode) {
        return switch (mode) {
            case "random" -> "random";
            case "hashed" -> "hashed";
            default -> "all";
        };
    }

    public static ParsedLuaRecord parseLuaContent(String content) {
        if (content == null || content.isBlank()) {
            return null;
        }
        Matcher matcher = LUA_CONTENT.matcher(content.trim());
        if (!matcher.matches()) {
            return null;
        }
        String logicalType = matcher.group(1).toUpperCase(Locale.ROOT);
        String script = matcher.group(2).trim();

        Matcher ifportupMatcher = IFPORTUP.matcher(script);
        if (ifportupMatcher.matches()) {
            int port = Integer.parseInt(ifportupMatcher.group(1));
            String arrayPart = ifportupMatcher.group(2);
            String selector = ifportupMatcher.group(3).toLowerCase(Locale.ROOT);
            String loadBalance = loadBalanceFromSelector(selector);
            List<String> values = parseLuaArray(arrayPart);
            List<String> displayValues = unformatValuesFromLua(logicalType, values);
            return new ParsedLuaRecord(logicalType, loadBalance, displayValues, true, port);
        }

        String loadBalance = "default";
        String arrayPart;
        if (script.startsWith(";return ")) {
            String expr = script.substring(";return ".length()).trim();
            if (expr.startsWith("pickrandom(") && expr.endsWith(")")) {
                loadBalance = "random";
                arrayPart = expr.substring("pickrandom(".length(), expr.length() - 1).trim();
            } else if (expr.startsWith("shuffle(") && expr.endsWith(")")) {
                loadBalance = "default";
                arrayPart = expr.substring("shuffle(".length(), expr.length() - 1).trim();
            } else {
                arrayPart = expr;
            }
        } else if (script.startsWith("pickrandom(") && script.endsWith(")")) {
            loadBalance = "random";
            arrayPart = script.substring("pickrandom(".length(), script.length() - 1).trim();
        } else if (script.startsWith("pickhashed(") && script.endsWith(")")) {
            loadBalance = "hashed";
            arrayPart = script.substring("pickhashed(".length(), script.length() - 1).trim();
        } else {
            return null;
        }

        List<String> values = parseLuaArray(arrayPart);
        List<String> displayValues = unformatValuesFromLua(logicalType, values);
        return new ParsedLuaRecord(logicalType, loadBalance, displayValues, false, null);
    }

    private static String loadBalanceFromSelector(String selector) {
        return switch (selector) {
            case "random" -> "random";
            case "hashed" -> "hashed";
            default -> "default";
        };
    }

    private static List<String> formatValuesForLua(String logicalType, List<String> rawValues) {
        List<String> formatted = new ArrayList<>();
        for (String raw : rawValues) {
            String value = raw == null ? "" : raw.trim();
            if (value.isEmpty()) {
                continue;
            }
            formatted.add(switch (logicalType.toUpperCase(Locale.ROOT)) {
                case "MX" -> formatMxForLua(value);
                case "SRV" -> formatSrvForLua(value);
                case "NS", "CNAME", "PTR", "DNAME" -> ensureTrailingDot(value);
                default -> value;
            });
        }
        return formatted;
    }

    private static List<String> unformatValuesFromLua(String logicalType, List<String> luaValues) {
        List<String> result = new ArrayList<>();
        for (String value : luaValues) {
            result.add(switch (logicalType.toUpperCase(Locale.ROOT)) {
                case "MX", "SRV" -> stripTrailingDotFromTarget(value);
                case "NS", "CNAME", "PTR", "DNAME" -> stripTrailingDot(value);
                default -> value;
            });
        }
        return result;
    }

    /**
     * PowerDNS LUA MX 返回完整 RDATA 字符串，例如 {@code 10 mx1.example.com}（优先级在引号内）。
     */
    private static String formatMxForLua(String value) {
        String[] parts = value.split("\\s+", 2);
        if (parts.length == 2 && isUnsigned16Token(parts[0])) {
            return parts[0] + " " + stripTrailingDot(parts[1]);
        }
        throw new IllegalArgumentException("MX LUA 值必须是「优先级 域名」格式: " + value);
    }

    /**
     * PowerDNS LUA SRV 返回完整 RDATA 字符串，例如 {@code 10 5 443 target.example.com}。
     */
    private static String formatSrvForLua(String value) {
        String[] tokens = value.split("\\s+");
        if (tokens.length == 4) {
            tokens[3] = stripTrailingDot(tokens[3]);
            return String.join(" ", tokens);
        }
        return value;
    }

    private static String stripTrailingDotFromTarget(String value) {
        String[] tokens = value.split("\\s+");
        if (tokens.length >= 2) {
            int last = tokens.length - 1;
            tokens[last] = stripTrailingDot(tokens[last]);
            return String.join(" ", tokens);
        }
        return stripTrailingDot(value);
    }

    private static List<String> parseLuaArray(String arrayPart) {
        if (arrayPart == null || arrayPart.isBlank()) {
            return List.of();
        }
        String body = arrayPart.trim();
        if (body.startsWith("{") && body.endsWith("}")) {
            body = body.substring(1, body.length() - 1);
        }
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuote = false;
        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);
            if (c == '\'' && (i == 0 || body.charAt(i - 1) != '\\')) {
                inQuote = !inQuote;
                continue;
            }
            if (!inQuote && c == ',') {
                values.add(unescapeLuaString(current.toString()));
                current.setLength(0);
                continue;
            }
            current.append(c);
        }
        if (!current.isEmpty()) {
            values.add(unescapeLuaString(current.toString()));
        }
        return values;
    }

    public static String extractLogicalTypeFromLuaContent(String luaContent) {
        if (luaContent == null || luaContent.isBlank()) {
            return "";
        }
        Matcher matcher = LUA_CONTENT.matcher(luaContent.trim());
        if (!matcher.matches()) {
            return "";
        }
        return matcher.group(1).toUpperCase(Locale.ROOT);
    }

    /**
     * E-ALIAS LUA：简单 ;return {ip,...} 形式（与 PowerDNS 原生语法一致）。
     */
    public static boolean isEAliasLuaContent(String luaContent) {
        if (luaContent == null || luaContent.isBlank()) {
            return false;
        }
        Matcher matcher = LUA_CONTENT.matcher(luaContent.trim());
        if (!matcher.matches()) {
            return false;
        }
        String logicalType = matcher.group(1).toUpperCase(Locale.ROOT);
        if (!"A".equals(logicalType) && !"AAAA".equals(logicalType)) {
            return false;
        }
        String script = matcher.group(2).trim();
        return script.startsWith(";return {")
                && !script.contains("if country(")
                && !script.contains("continent(")
                && !script.contains("country(")
                && !script.contains("region(")
                && !script.contains("asnum(")
                && !script.contains("geoiplookup(")
                && !script.contains("elseif")
                && !script.startsWith("pickrandom(")
                && !script.startsWith("pickhashed(")
                && !script.startsWith("ifportup(");
    }

    public static boolean isGeoRoutingLuaContent(String luaContent) {
        if (luaContent == null || luaContent.isBlank()) {
            return false;
        }
        Matcher matcher = LUA_CONTENT.matcher(luaContent.trim());
        if (!matcher.matches()) {
            return false;
        }
        String script = matcher.group(2);
        return script.contains("continent(")
                || script.contains("country(")
                || script.contains("region(")
                || script.contains("asnum(")
                || script.contains("geoiplookup(");
    }

    /**
     * 记录集/负载均衡 LUA（非地理分流）。与 E-ALIAS 同为 ;return {} 时由同步上下文区分，合并时一并替换。
     */
    public static boolean isRecordSetLoadBalanceLuaContent(String luaContent) {
        if (luaContent == null || luaContent.isBlank()) {
            return false;
        }
        if (isGeoRoutingLuaContent(luaContent)) {
            return false;
        }
        Matcher matcher = LUA_CONTENT.matcher(luaContent.trim());
        if (!matcher.matches()) {
            return false;
        }
        String script = matcher.group(2).trim();
        return script.startsWith(";return {")
                || script.startsWith("pickrandom(")
                || script.startsWith("pickhashed(")
                || script.startsWith("ifportup(");
    }

    public static boolean isManagedNonEaliasLuaContent(String luaContent) {
        return isGeoRoutingLuaContent(luaContent) || isRecordSetLoadBalanceLuaContent(luaContent);
    }

    /**
     * 地理分流同步时用于保留同主机 E-ALIAS LUA 的上下文（按内容或 IP 集合匹配，避免顺序差异导致误删）。
     */
    public record LuaPreservationContext(
            Set<String> exactContents,
            Set<String> ealiasLogicalTypes,
            Map<String, Set<String>> ealiasValueSetsByLogicalType
    ) {
        public static LuaPreservationContext empty() {
            return new LuaPreservationContext(Set.of(), Set.of(), Map.of());
        }

        public LuaPreservationContext {
            exactContents = exactContents == null ? Set.of() : Set.copyOf(exactContents);
            ealiasLogicalTypes = ealiasLogicalTypes == null ? Set.of() : Set.copyOf(ealiasLogicalTypes);
            ealiasValueSetsByLogicalType = ealiasValueSetsByLogicalType == null ? Map.of() : Map.copyOf(ealiasValueSetsByLogicalType);
        }

        public boolean shouldPreserve(String content, String logicalType) {
            if (content == null || logicalType == null) {
                return false;
            }
            if (exactContents.contains(content)) {
                return true;
            }
            String upperType = logicalType.toUpperCase(Locale.ROOT);
            if (!ealiasLogicalTypes.contains(upperType) || !isEAliasLuaContent(content)) {
                return false;
            }
            Set<String> expectedValues = ealiasValueSetsByLogicalType.get(upperType);
            if (expectedValues == null) {
                // 目标解析失败时仍保留现有 E-ALIAS 形态 LUA，避免被 A 记录同步覆盖
                return true;
            }
            if (expectedValues.isEmpty()) {
                return false;
            }
            Set<String> actualValues = extractSimpleReturnValueSet(content);
            return actualValues != null && actualValues.equals(expectedValues);
        }
    }

    public static Set<String> extractSimpleReturnValueSet(String luaContent) {
        ParsedLuaRecord parsed = parseLuaContent(luaContent);
        if (parsed == null || parsed.values() == null || parsed.values().isEmpty()) {
            return null;
        }
        return new HashSet<>(parsed.values());
    }

    public static String buildEAliasLuaContent(String logicalType, List<String> ips) {
        if (ips == null || ips.isEmpty()) {
            throw new IllegalArgumentException("E-ALIAS IP 列表不能为空");
        }
        String arrayBody = ips.stream()
                .map(PowerDnsLuaUtil::luaQuote)
                .reduce((a, b) -> a + "," + b)
                .orElse("");
        return logicalType.toUpperCase(Locale.ROOT) + " \";return {" + arrayBody + "}\"";
    }

    static String luaQuote(String value) {
        return "'" + value.replace("\\", "\\\\").replace("'", "\\'") + "'";
    }

    private static String unescapeLuaString(String value) {
        return value.replace("\\'", "'").replace("\\\\", "\\");
    }

    private static String ensureTrailingDot(String value) {
        if (value == null || value.isBlank() || ".".equals(value.trim())) {
            return value == null ? "" : value.trim();
        }
        String trimmed = value.trim();
        return trimmed.endsWith(".") ? trimmed : trimmed + ".";
    }

    private static String stripTrailingDot(String value) {
        if (value == null) {
            return "";
        }
        return value.endsWith(".") ? value.substring(0, value.length() - 1) : value;
    }

    public record ParsedLuaRecord(String logicalType, String loadBalance, List<String> values,
                                  boolean healthCheckEnabled, Integer healthCheckPort) {
    }
}
