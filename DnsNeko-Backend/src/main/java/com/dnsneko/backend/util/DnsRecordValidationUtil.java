package com.dnsneko.backend.util;

import com.dnsneko.backend.dto.DnsRecordRequest;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.exception.BusinessException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * DNS 记录字段校验（含 PowerDNS 扩展类型）
 */
public final class DnsRecordValidationUtil {

    private static final List<String> STANDARD_TYPES = List.of(
            "A", "AAAA", "CNAME", "MX", "TXT", "NS", "SRV", "CAA"
    );

    private static final List<String> POWERDNS_EXTENDED_TYPES = List.of(
            "LOC", "HINFO", "RP", "SSHFP", "TLSA", "DS", "OPENPGPKEY", "CERT", "NAPTR", "AFSDB", "DNAME", "PTR", "ALIAS", "E-ALIAS"
    );

    private static final Set<String> NO_WILDCARD_TYPES = Set.of("NS", "TXT", "SRV", "DS");

    private static final Pattern IPV4 = Pattern.compile(
            "^((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$"
    );
    private static final Pattern IPV6 = Pattern.compile(
            "^(?:(?:[0-9A-Fa-f]{1,4}:){7}[0-9A-Fa-f]{1,4}|(?:[0-9A-Fa-f]{1,4}:){1,7}:|(?:[0-9A-Fa-f]{1,4}:){1,6}:[0-9A-Fa-f]{1,4}|(?:[0-9A-Fa-f]{1,4}:){1,5}(?::[0-9A-Fa-f]{1,4}){1,2}|(?:[0-9A-Fa-f]{1,4}:){1,4}(?::[0-9A-Fa-f]{1,4}){1,3}|(?:[0-9A-Fa-f]{1,4}:){1,3}(?::[0-9A-Fa-f]{1,4}){1,4}|(?:[0-9A-Fa-f]{1,4}:){1,2}(?::[0-9A-Fa-f]{1,4}){1,5}|[0-9A-Fa-f]{1,4}:(?:(?::[0-9A-Fa-f]{1,4}){1,6})|:(?:(?::[0-9A-Fa-f]{1,4}){1,7}|:))$"
    );
    private static final Pattern DOMAIN = Pattern.compile(
            "^(?=.{1,253}\\.?$)(?!-)(?:[a-zA-Z0-9_](?:[a-zA-Z0-9_-]{0,61}[a-zA-Z0-9_])?\\.)+[a-zA-Z]{2,}\\.?$"
    );
    private static final Pattern HINFO = Pattern.compile("^\"[^\"]*\"\\s+\"[^\"]*\"$");
    private static final Pattern LOC = Pattern.compile(
            "^(?:0\\s+)?\\d+\\s+\\d+(?:\\.\\d+)?\\s+\\d+(?:\\.\\d+)?\\s+[NSns]\\s+\\d+\\s+\\d+(?:\\.\\d+)?\\s+\\d+(?:\\.\\d+)?\\s+[EWew]\\s+[-\\d.]+\\s*[mM]\\s+[\\d.]+\\s*[mM]\\s+[\\d.]+\\s*[mM]\\s+[\\d.]+\\s*[mM]$"
    );
    private static final Pattern SSHFP = Pattern.compile("^([0-9]{1,3})\\s+([0-9]{1,3})\\s+([0-9A-Fa-f]+)$");
    private static final Pattern TLSA = Pattern.compile("^([0-9]{1,3})\\s+([0-9]{1,3})\\s+([0-9]{1,3})\\s+([0-9A-Fa-f]+)$");
    private static final Pattern DS = Pattern.compile("^([0-9]{1,5})\\s+([0-9]{1,3})\\s+([0-9]{1,3})\\s+([0-9A-Fa-f]+)$");
    private static final Pattern OPENPGPKEY = Pattern.compile("^[A-Za-z0-9+/=]{16,}$");
    private static final Pattern CERT = Pattern.compile("^([0-9]{1,5})\\s+([0-9]{1,5})\\s+([0-9]{1,3})\\s+(.+)$");
    private static final Pattern NAPTR = Pattern.compile("^([0-9]{1,5})\\s+([0-9]{1,5})\\s+(.+)$");
    private static final Pattern AFSDB = Pattern.compile("^(1|2)\\s+(.+)$");

    private DnsRecordValidationUtil() {
    }

    public static boolean isPowerDnsProvider(RootDomain rootDomain) {
        return rootDomain != null && "powerdns".equalsIgnoreCase(rootDomain.getDnsProvider());
    }

    public static boolean isPowerDnsExtendedType(String type) {
        if (type == null || type.isBlank()) {
            return false;
        }
        return POWERDNS_EXTENDED_TYPES.contains(type.toUpperCase(Locale.ROOT));
    }

    public static List<String> getAllowedTypes(RootDomain rootDomain) {
        if (isPowerDnsProvider(rootDomain)) {
            return concat(STANDARD_TYPES, POWERDNS_EXTENDED_TYPES);
        }
        return STANDARD_TYPES;
    }

    public static void validateAndNormalize(DnsRecordRequest request, RootDomain rootDomain) {
        if (request.getType() == null || request.getType().trim().isEmpty()) {
            throw BusinessException.keyed(400, "dns.validation.type_required");
        }

        String type = request.getType().trim().toUpperCase(Locale.ROOT);
        boolean recordSet = request.getRecordMode() != null && request.getRecordMode() == 1;

        // NS：禁用线路与记录集；旧 LUA/记录集数据在同步时写为普通 NS
        if ("NS".equals(type)) {
            request.setLine("default");
            if (recordSet) {
                List<String> values = PowerDnsLuaUtil.splitMultiValues(request.getValue());
                if (values.size() > 1) {
                    throw BusinessException.keyed(400, "dns.validation.ns_rrset_unsupported");
                }
                request.setRecordMode(0);
                if (!values.isEmpty()) {
                    request.setValue(values.get(0));
                }
                request.setLoadBalance(null);
                request.setHealthCheckEnabled(0);
                request.setHealthCheckPort(null);
                recordSet = false;
            }
        }

        if (recordSet) {
            validateRecordSetRequest(request, rootDomain, type);
            return;
        }

        if (EAliasUtil.isAliasFamilyType(type)) {
            if (!isPowerDnsProvider(rootDomain)) {
                throw BusinessException.keyed(400, "dns.validation.type_powerdns_only", type);
            }
        }

        if (!getAllowedTypes(rootDomain).contains(type)) {
            if (isPowerDnsExtendedType(type)) {
                throw BusinessException.keyed(400, "dns.validation.record_type_powerdns_only");
            }
            throw BusinessException.keyed(400, "dns.validation.unsupported_record_type");
        }

        String hostRecord = request.getName() == null ? "" : request.getName().trim();
        if (request.getValue() == null || request.getValue().trim().isEmpty()) {
            throw BusinessException.keyed(400, "dns.validation.content_required");
        }
        String value = request.getValue().trim();

        if (hostRecord.isEmpty()) {
            if ("NS".equals(type)) {
                throw BusinessException.keyed(400, "dns.validation.ns_host_required");
            }
            hostRecord = "@";
        }

        validateHostRecord(hostRecord, type);
        validateValueByType(type, value, request);

        if (request.getLine() == null || request.getLine().trim().isEmpty()) {
            request.setLine("default");
        }

        request.setType(type);
        request.setName(hostRecord);
        request.setValue(value);
    }

    private static void validateRecordSetRequest(DnsRecordRequest request, RootDomain rootDomain, String type) {
        if (!isPowerDnsProvider(rootDomain)) {
            throw BusinessException.keyed(400, "dns.rrset.powerdns_only");
        }
        if (!PowerDnsLuaUtil.isRecordSetType(type)) {
            throw BusinessException.keyed(400, "dns.rrset.unsupported_types");
        }

        String hostRecord = request.getName() == null ? "" : request.getName().trim();
        if (hostRecord.isEmpty()) {
            if ("NS".equals(type)) {
                throw BusinessException.keyed(400, "dns.validation.ns_host_required");
            }
            hostRecord = "@";
        }
        validateHostRecord(hostRecord, type);

        if (request.getValue() == null || request.getValue().trim().isEmpty()) {
            throw BusinessException.keyed(400, "dns.validation.content_required");
        }

        List<String> values = PowerDnsLuaUtil.splitMultiValues(request.getValue());
        if (values.size() < 2) {
            throw BusinessException.keyed(400, "dns.rrset.min_values");
        }
        if (values.size() > 100) {
            throw BusinessException.keyed(400, "dns.rrset.max_values");
        }

        for (String item : values) {
            validateRecordSetItem(type, item);
        }

        String loadBalance = PowerDnsLuaUtil.normalizeLoadBalance(request.getLoadBalance());
        if (!Set.of("default", "random", "hashed").contains(loadBalance)) {
            throw BusinessException.keyed(400, "dns.rrset.unsupported_lb_mode");
        }

        boolean healthCheckEnabled = request.getHealthCheckEnabled() != null && request.getHealthCheckEnabled() == 1;
        if (healthCheckEnabled) {
            if (!PowerDnsLuaUtil.supportsHealthCheck(type)) {
                throw BusinessException.keyed(400, "dns.rrset.health_check_types");
            }
            if (request.getHealthCheckPort() == null || request.getHealthCheckPort() < 1 || request.getHealthCheckPort() > 65535) {
                throw BusinessException.keyed(400, "dns.rrset.health_check_port_invalid");
            }
        } else {
            request.setHealthCheckPort(null);
        }

        String joined = PowerDnsLuaUtil.joinDisplayValues(values);
        if (joined.length() > 2000) {
            throw BusinessException.keyed(400, "dns.validation.content_too_long_2000");
        }

        if (request.getLine() == null || request.getLine().trim().isEmpty()) {
            request.setLine("default");
        }

        request.setType(type);
        request.setName(hostRecord);
        request.setValue(joined);
        request.setRecordMode(1);
        request.setLoadBalance(loadBalance);
        request.setHealthCheckEnabled(healthCheckEnabled ? 1 : 0);
        request.setPriority(null);
    }

    private static void validateRecordSetItem(String type, String value) {
        switch (type) {
            case "A" -> {
                if (!IPV4.matcher(value).matches()) {
                    throw BusinessException.keyed(400, "dns.rrset.a_value_invalid", value);
                }
            }
            case "AAAA" -> {
                if (!IPV6.matcher(value).matches()) {
                    throw BusinessException.keyed(400, "dns.rrset.aaaa_value_invalid", value);
                }
            }
            case "TXT" -> {
                if (value.length() >= 512) {
                    throw BusinessException.keyed(400, "dns.rrset.txt_value_too_long");
                }
                if (!value.matches("^[a-zA-Z0-9 _\\-~=:;/.@+^!*,]*$")) {
                    throw BusinessException.keyed(400, "dns.rrset.txt_value_invalid_chars", value);
                }
            }
            case "MX" -> validateRecordSetMxValue(value);
            case "SRV" -> validateRecordSetSrvValue(value);
            case "NS" -> {
                if (!isValidDomainName(stripTrailingDot(value))) {
                    throw BusinessException.keyed(400, "dns.rrset.ns_value_invalid", value);
                }
            }
            default -> throw BusinessException.keyed(400, "dns.rrset.unsupported_type");
        }
    }

    private static void validateRecordSetMxValue(String value) {
        String[] parts = value.split("\\s+", 2);
        if (parts.length != 2) {
            throw BusinessException.keyed(400, "dns.rrset.mx_value_format", value);
        }
        validateUnsigned16(parts[0], "MX priority");
        if (!isValidDomainName(stripTrailingDot(parts[1]))) {
            throw BusinessException.keyed(400, "dns.rrset.mx_value_format", value);
        }
    }

    private static void validateRecordSetSrvValue(String value) {
        String[] srvParts = value.split("\\s+");
        if (srvParts.length != 4) {
            throw BusinessException.keyed(400, "dns.rrset.srv_value_format");
        }
        validateUnsigned16(srvParts[0], "SRV priority");
        validateUnsigned16(srvParts[1], "SRV weight");
        validateUnsigned16(srvParts[2], "SRV port");
        if (!isValidDomainName(stripTrailingDot(srvParts[3]))) {
            throw BusinessException.keyed(400, "dns.rrset.srv_target_invalid");
        }
    }

    private static void validateHostRecord(String hostRecord, String type) {
        if (hostRecord.length() > 100) {
            throw BusinessException.keyed(400, "dns.validation.host_too_long");
        }
        if (hostRecord.contains("*") && NO_WILDCARD_TYPES.contains(type)) {
            throw BusinessException.keyed(400, "dns.validation.wildcard_unsupported", type);
        }
        if (!isValidHostRecord(hostRecord, type)) {
            throw BusinessException.keyed(400, "dns.validation.host_format_invalid");
        }
    }

    private static void validateValueByType(String type, String value, DnsRecordRequest request) {
        if (value.length() > 500) {
            throw BusinessException.keyed(400, "dns.validation.content_too_long_500");
        }

        switch (type) {
            case "A" -> {
                if (!IPV4.matcher(value).matches()) {
                    throw BusinessException.keyed(400, "dns.validation.a_value_invalid");
                }
            }
            case "AAAA" -> {
                if (!IPV6.matcher(value).matches()) {
                    throw BusinessException.keyed(400, "dns.validation.aaaa_value_invalid");
                }
            }
            case "CNAME", "NS", "DNAME", "PTR", "ALIAS", "E-ALIAS" -> {
                if (!isValidDomainName(value)) {
                    throw BusinessException.keyed(400, "dns.validation.domain_value_invalid", type);
                }
            }
            case "MX" -> {
                if (!isValidDomainName(value)) {
                    throw BusinessException.keyed(400, "dns.validation.mx_value_invalid");
                }
                if (request.getPriority() == null || request.getPriority() < 0 || request.getPriority() > 65535) {
                    throw BusinessException.keyed(400, "dns.validation.mx_priority_range");
                }
            }
            case "TXT" -> {
                if (value.length() >= 512) {
                    throw BusinessException.keyed(400, "dns.validation.txt_value_too_long");
                }
                if (!value.matches("^[a-zA-Z0-9 _\\-~=:;/.@+^!*,]*$")) {
                    throw BusinessException.keyed(400, "dns.validation.txt_value_invalid_chars");
                }
            }
            case "SRV" -> validateSrvValue(value, request);
            case "CAA" -> validateCaaValue(value);
            case "LOC" -> {
                if (!LOC.matcher(value).matches()) {
                    throw BusinessException.keyed(400, "dns.validation.loc_value_format");
                }
            }
            case "HINFO" -> {
                if (!HINFO.matcher(value).matches()) {
                    throw BusinessException.keyed(400, "dns.validation.hinfo_value_format");
                }
            }
            case "RP" -> validateRpValue(value);
            case "SSHFP" -> validateSshfpValue(value);
            case "TLSA" -> validateTlsaValue(value);
            case "DS" -> validateDsValue(value);
            case "OPENPGPKEY" -> {
                if (!OPENPGPKEY.matcher(value).matches()) {
                    throw BusinessException.keyed(400, "dns.validation.openpgpkey_value_invalid");
                }
            }
            case "CERT" -> validateCertValue(value);
            case "NAPTR" -> validateNaptrValue(value);
            case "AFSDB" -> validateAfsdbValue(value);
            default -> throw BusinessException.keyed(400, "dns.validation.unsupported_record_type");
        }
    }

    private static void validateSrvValue(String value, DnsRecordRequest request) {
        String[] srvParts = value.split("\\s+");
        if (srvParts.length != 4) {
            throw BusinessException.keyed(400, "dns.validation.srv_value_format");
        }
        validateUnsigned16(srvParts[0], "SRV priority");
        validateUnsigned16(srvParts[1], "SRV weight");
        validateUnsigned16(srvParts[2], "SRV port");
        if (!isValidDomainName(srvParts[3])) {
            throw BusinessException.keyed(400, "dns.validation.srv_target_invalid");
        }
        request.setPriority(Integer.parseInt(srvParts[0]));
    }

    private static void validateCaaValue(String value) {
        String[] caaParts = value.split("\\s+", 3);
        if (caaParts.length != 3) {
            throw BusinessException.keyed(400, "dns.validation.caa_value_format");
        }
        validateByteRange(caaParts[0], "CAA flag");
        if (!caaParts[1].matches("^[a-zA-Z][a-zA-Z0-9]*$")) {
            throw BusinessException.keyed(400, "dns.validation.caa_tag_invalid");
        }
        if (caaParts[2].trim().isEmpty()) {
            throw BusinessException.keyed(400, "dns.validation.caa_value_empty");
        }
    }

    private static void validateRpValue(String value) {
        String[] parts = value.split("\\s+", 2);
        if (parts.length != 2) {
            throw BusinessException.keyed(400, "dns.validation.rp_value_format");
        }
        if (!isValidDomainName(stripTrailingDot(parts[0])) || !isValidDomainName(stripTrailingDot(parts[1]))) {
            throw BusinessException.keyed(400, "dns.validation.rp_domains_invalid");
        }
    }

    private static void validateSshfpValue(String value) {
        var matcher = SSHFP.matcher(value);
        if (!matcher.matches()) {
            throw BusinessException.keyed(400, "dns.validation.sshfp_value_format");
        }
        validateByteRange(matcher.group(1), "SSHFP algorithm");
        validateByteRange(matcher.group(2), "SSHFP fingerprint type");
        String fingerprint = matcher.group(3);
        if (fingerprint.length() < 40 || !fingerprint.matches("[0-9A-Fa-f]+")) {
            throw BusinessException.keyed(400, "dns.validation.sshfp_fingerprint_invalid");
        }
    }

    private static void validateTlsaValue(String value) {
        var matcher = TLSA.matcher(value);
        if (!matcher.matches()) {
            throw BusinessException.keyed(400, "dns.validation.tlsa_value_format");
        }
        validateByteRange(matcher.group(1), "TLSA usage");
        validateByteRange(matcher.group(2), "TLSA selector");
        validateByteRange(matcher.group(3), "TLSA matching type");
        String certData = matcher.group(4);
        if (certData.length() < 8 || !certData.matches("[0-9A-Fa-f]+")) {
            throw BusinessException.keyed(400, "dns.validation.tlsa_cert_data_invalid");
        }
    }

    private static void validateDsValue(String value) {
        var matcher = DS.matcher(value);
        if (!matcher.matches()) {
            throw BusinessException.keyed(400, "dns.validation.ds_value_format");
        }
        validateUnsigned16(matcher.group(1), "DS key-tag");
        validateByteRange(matcher.group(2), "DS algorithm");
        validateByteRange(matcher.group(3), "DS digest-type");
        String digest = matcher.group(4);
        if (!digest.matches("[0-9A-Fa-f]+")) {
            throw BusinessException.keyed(400, "dns.validation.ds_digest_invalid");
        }
        int digestType = Integer.parseInt(matcher.group(3));
        Integer expectedLength = switch (digestType) {
            case 1 -> 40;
            case 2 -> 64;
            case 4 -> 96;
            default -> null;
        };
        if (expectedLength != null) {
            if (digest.length() != expectedLength) {
                throw BusinessException.keyed(400, "dns.validation.ds_digest_length_mismatch");
            }
        } else if (digest.length() < 40) {
            throw BusinessException.keyed(400, "dns.validation.ds_digest_invalid");
        }
    }

    private static void validateCertValue(String value) {
        var matcher = CERT.matcher(value);
        if (!matcher.matches()) {
            throw BusinessException.keyed(400, "dns.validation.cert_value_format");
        }
        validateUnsigned16(matcher.group(1), "CERT type");
        validateUnsigned16(matcher.group(2), "CERT key tag");
        validateByteRange(matcher.group(3), "CERT algorithm");
        String certData = matcher.group(4).trim();
        if (certData.isEmpty()) {
            throw BusinessException.keyed(400, "dns.validation.cert_data_empty");
        }
    }

    private static void validateNaptrValue(String value) {
        var matcher = NAPTR.matcher(value);
        if (!matcher.matches()) {
            throw BusinessException.keyed(400, "dns.validation.naptr_value_invalid");
        }
        validateUnsigned16(matcher.group(1), "NAPTR order");
        validateUnsigned16(matcher.group(2), "NAPTR preference");
        String rest = matcher.group(3).trim();
        if (rest.isEmpty()) {
            throw BusinessException.keyed(400, "dns.validation.naptr_fields_missing");
        }
        String[] fields = splitNaptrFields(rest);
        if (fields.length < 3) {
            throw BusinessException.keyed(400, "dns.validation.naptr_value_format");
        }
    }

    private static void validateAfsdbValue(String value) {
        var matcher = AFSDB.matcher(value);
        if (!matcher.matches()) {
            throw BusinessException.keyed(400, "dns.validation.afsdb_value_format");
        }
        if (!isValidDomainName(stripTrailingDot(matcher.group(2).trim()))) {
            throw BusinessException.keyed(400, "dns.validation.afsdb_hostname_invalid");
        }
    }

    private static String[] splitNaptrFields(String rest) {
        java.util.List<String> fields = new java.util.ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < rest.length(); i++) {
            char c = rest.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
                current.append(c);
                continue;
            }
            if (!inQuotes && Character.isWhitespace(c)) {
                if (!current.isEmpty()) {
                    fields.add(current.toString());
                    current.setLength(0);
                }
                continue;
            }
            current.append(c);
        }
        if (!current.isEmpty()) {
            fields.add(current.toString());
        }
        return fields.toArray(new String[0]);
    }

    private static boolean isValidHostRecord(String hostRecord, String type) {
        if ("@".equals(hostRecord)) {
            return true;
        }
        if (hostRecord.isEmpty()) {
            return false;
        }
        if ("*".equals(hostRecord)) {
            return !"SRV".equals(type);
        }
        if (hostRecord.startsWith("*.")) {
            if (NO_WILDCARD_TYPES.contains(type)) {
                return false;
            }
            String rest = hostRecord.substring(2);
            if (rest.isEmpty() || rest.startsWith(".") || rest.endsWith(".") || rest.startsWith("-") || rest.endsWith("-")) {
                return false;
            }
            for (int i = 0; i < rest.length(); i++) {
                char c = rest.charAt(i);
                if (c == '.' || c == '-' || c == '_' || Character.isLetterOrDigit(c)) {
                    continue;
                }
                return false;
            }
            return true;
        }
        if (hostRecord.startsWith(".") || hostRecord.endsWith(".") || hostRecord.startsWith("-") || hostRecord.endsWith("-")) {
            return false;
        }
        for (int i = 0; i < hostRecord.length(); i++) {
            char current = hostRecord.charAt(i);
            if (current == '.' || current == '-' || current == '_') {
                continue;
            }
            if (!Character.isLetterOrDigit(current)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isValidDomainName(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        return DOMAIN.matcher(value).matches() && !IPV4.matcher(value).matches();
    }

    private static String stripTrailingDot(String value) {
        if (value == null) {
            return "";
        }
        return value.endsWith(".") ? value.substring(0, value.length() - 1) : value;
    }

    private static void validateUnsigned16(String value, String label) {
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < 0 || parsed > 65535) {
                throw BusinessException.keyed(400, "dns.validation.number_range_65535", label);
            }
        } catch (NumberFormatException ex) {
            throw BusinessException.keyed(400, "dns.validation.number_format_65535", label);
        }
    }

    private static void validateByteRange(String value, String label) {
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < 0 || parsed > 255) {
                throw BusinessException.keyed(400, "dns.validation.number_range_255", label);
            }
        } catch (NumberFormatException ex) {
            throw BusinessException.keyed(400, "dns.validation.number_format_255", label);
        }
    }

    private static List<String> concat(List<String> first, List<String> second) {
        List<String> result = new ArrayList<>(first.size() + second.size());
        result.addAll(first);
        result.addAll(second);
        return result;
    }

    public static void assertAliasFamilyAvailable(String type, long existingCount) {
        if (!EAliasUtil.isAliasFamilyType(type)) {
            return;
        }
        if (existingCount > 0) {
            throw BusinessException.keyed(400, "alias.conflict_at_host");
        }
    }
}
