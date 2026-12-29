package com.dnsneko.backend.util;

import com.dnsneko.backend.enums.ExternalDomainDnsQueryProvider;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.xbill.DNS.AAAARecord;
import org.xbill.DNS.ARecord;
import org.xbill.DNS.DClass;
import org.xbill.DNS.Lookup;
import org.xbill.DNS.Message;
import org.xbill.DNS.Name;
import org.xbill.DNS.NSRecord;
import org.xbill.DNS.Rcode;
import org.xbill.DNS.Record;
import org.xbill.DNS.Section;
import org.xbill.DNS.SimpleResolver;
import org.xbill.DNS.TXTRecord;
import org.xbill.DNS.Type;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

@Slf4j
public final class DnsLookupUtil {

    private static final int TIMEOUT_SECONDS = 5;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(TIMEOUT_SECONDS))
            .build();

    private DnsLookupUtil() {
    }

    public enum RecordKind {
        A("A", Type.A, 1),
        AAAA("AAAA", Type.AAAA, 28),
        NS("NS", Type.NS, 2),
        TXT("TXT", Type.TXT, 16);

        private final String name;
        private final int dnsJavaType;
        private final int dohType;

        RecordKind(String name, int dnsJavaType, int dohType) {
            this.name = name;
            this.dnsJavaType = dnsJavaType;
            this.dohType = dohType;
        }
    }

    public record LookupResult(boolean success, List<String> values, String errorMessage) {
        public static LookupResult ok(List<String> values) {
            return new LookupResult(true, values == null ? List.of() : values, null);
        }

        public static LookupResult failed(String message) {
            return new LookupResult(false, List.of(), message);
        }
    }

    public static LookupResult lookup(ExternalDomainDnsQueryProvider provider, RecordKind kind, String name) {
        if (provider == null || !provider.isEnabled()) {
            return LookupResult.failed("DNS query provider is disabled");
        }
        if (name == null || name.isBlank()) {
            return LookupResult.failed("Query name is empty");
        }
        return switch (provider) {
            case LOCAL -> lookupLocal(kind, name);
            case ALI_DOH, CLOUDFLARE_DOH, GOOGLE_DOH -> lookupDoh(provider, kind, name);
            case NONE -> LookupResult.failed("DNS query provider is none");
        };
    }

    private static LookupResult lookupLocal(RecordKind kind, String name) {
        String normalized = ExternalDomainNameUtil.normalizeDomain(name);
        try {
            SimpleResolver resolver = new SimpleResolver();
            resolver.setTimeout(TIMEOUT_SECONDS);
            Lookup lookup = new Lookup(normalized, kind.dnsJavaType);
            lookup.setResolver(resolver);
            Record[] records = lookup.run();
            if (lookup.getResult() != Lookup.SUCCESSFUL) {
                return LookupResult.failed("Local DNS lookup failed: " + lookup.getErrorString());
            }
            if (records == null) {
                return LookupResult.ok(List.of());
            }
            return LookupResult.ok(extractLocalRecords(kind, records));
        } catch (Exception e) {
            log.warn("Local {} lookup failed for {}: {}", kind.name, normalized, e.getMessage());
            return LookupResult.failed(e.getMessage());
        }
    }

    private static List<String> extractLocalRecords(RecordKind kind, Record[] records) {
        List<String> values = new ArrayList<>();
        for (Record record : records) {
            if (kind == RecordKind.A && record instanceof ARecord aRecord) {
                values.add(aRecord.getAddress().getHostAddress());
            } else if (kind == RecordKind.AAAA && record instanceof AAAARecord aaaaRecord) {
                values.add(normalizeIpv6(aaaaRecord.getAddress().getHostAddress()));
            } else if (kind == RecordKind.NS && record instanceof NSRecord nsRecord) {
                values.add(ExternalDomainNameUtil.normalizeDomain(nsRecord.getTarget().toString(true)));
            } else if (kind == RecordKind.TXT && record instanceof TXTRecord txtRecord) {
                for (String part : txtRecord.getStrings()) {
                    if (part != null) {
                        values.add(part.trim());
                    }
                }
            }
        }
        return values;
    }

    private static String normalizeIpv6(String ip) {
        if (ip == null) {
            return "";
        }
        return ip.toLowerCase(Locale.ROOT);
    }

    private static LookupResult lookupDoh(ExternalDomainDnsQueryProvider provider, RecordKind kind, String name) {
        if (provider == ExternalDomainDnsQueryProvider.ALI_DOH) {
            return lookupDohWire(provider, kind, name);
        }
        return lookupDohJson(provider, kind, name);
    }

    private static LookupResult lookupDohJson(ExternalDomainDnsQueryProvider provider, RecordKind kind, String name) {
        String normalized = ExternalDomainNameUtil.normalizeDomain(name);
        String endpoint = provider.getDohEndpoint();
        if (endpoint == null || endpoint.isBlank()) {
            return LookupResult.failed("DoH endpoint is not configured");
        }
        try {
            String url = endpoint + "?name=" + URLEncoder.encode(normalized, StandardCharsets.UTF_8)
                    + "&type=" + kind.dohType;
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                    .header("Accept", "application/dns-json")
                    .GET()
                    .build();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return LookupResult.failed("DoH HTTP " + response.statusCode());
            }
            JsonNode body = OBJECT_MAPPER.readTree(response.body());
            int status = body.path("Status").asInt(-1);
            if (status == 2 || status == 5 || status < 0) {
                return LookupResult.failed("DoH response status " + status);
            }
            List<String> values = new ArrayList<>();
            collectDohRecords(body.path("Answer"), kind, values);
            if (kind == RecordKind.NS) {
                collectDohRecords(body.path("Authority"), kind, values);
            }
            return LookupResult.ok(values);
        } catch (Exception e) {
            log.warn("DoH {} lookup failed for {} via {}: {}", kind.name, normalized, provider.getCode(), e.getMessage());
            return LookupResult.failed(e.getMessage());
        }
    }

    /**
     * 阿里公共 DNS DoH 仅支持 RFC 8484（application/dns-message），不支持 application/dns-json。
     */
    private static LookupResult lookupDohWire(ExternalDomainDnsQueryProvider provider, RecordKind kind, String name) {
        String normalized = ExternalDomainNameUtil.normalizeDomain(name);
        String endpoint = provider.getDohEndpoint();
        if (endpoint == null || endpoint.isBlank()) {
            return LookupResult.failed("DoH endpoint is not configured");
        }
        try {
            Name queryName = Name.fromString(normalized + ".");
            Record question = Record.newRecord(queryName, kind.dnsJavaType, DClass.IN);
            Message query = Message.newQuery(question);
            String dnsParam = Base64.getUrlEncoder().withoutPadding().encodeToString(query.toWire());
            String url = endpoint + "?dns=" + dnsParam;
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                    .header("Accept", "application/dns-message")
                    .GET()
                    .build();
            HttpResponse<byte[]> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String errorBody = response.body() == null ? "" : new String(response.body(), StandardCharsets.UTF_8);
                return LookupResult.failed("DoH HTTP " + response.statusCode() + (errorBody.isBlank() ? "" : ": " + errorBody));
            }
            byte[] body = response.body();
            if (body == null || body.length == 0) {
                return LookupResult.failed("DoH response body is empty");
            }
            Message responseMessage = new Message(body);
            int rcode = responseMessage.getHeader().getRcode();
            if (rcode == Rcode.SERVFAIL || rcode == Rcode.REFUSED || rcode == Rcode.FORMERR) {
                return LookupResult.failed("DoH rcode " + Rcode.string(rcode));
            }
            return LookupResult.ok(extractWireRecords(responseMessage, kind));
        } catch (Exception e) {
            log.warn("DoH wire {} lookup failed for {} via {}: {}", kind.name, normalized, provider.getCode(), e.getMessage());
            return LookupResult.failed(e.getMessage());
        }
    }

    private static List<String> extractWireRecords(Message response, RecordKind kind) {
        List<String> values = new ArrayList<>();
        int[] sections = kind == RecordKind.NS
                ? new int[]{Section.ANSWER, Section.AUTHORITY}
                : new int[]{Section.ANSWER};
        for (int section : sections) {
            Record[] records = response.getSectionArray(section);
            if (records == null) {
                continue;
            }
            for (Record record : records) {
                if (kind == RecordKind.A && record instanceof ARecord aRecord) {
                    values.add(aRecord.getAddress().getHostAddress());
                } else if (kind == RecordKind.AAAA && record instanceof AAAARecord aaaaRecord) {
                    values.add(normalizeIpv6(aaaaRecord.getAddress().getHostAddress()));
                } else if (kind == RecordKind.NS && record instanceof NSRecord nsRecord) {
                    values.add(ExternalDomainNameUtil.normalizeDomain(nsRecord.getTarget().toString(true)));
                } else if (kind == RecordKind.TXT && record instanceof TXTRecord txtRecord) {
                    for (String part : txtRecord.getStrings()) {
                        if (part != null) {
                            values.add(part.trim());
                        }
                    }
                }
            }
        }
        return values;
    }

    private static void collectDohRecords(JsonNode records, RecordKind kind, List<String> values) {
        if (!records.isArray()) {
            return;
        }
        for (JsonNode record : records) {
            if (record.path("type").asInt() != kind.dohType) {
                continue;
            }
            String data = record.path("data").asText("");
            if (data.isBlank()) {
                continue;
            }
            if (kind == RecordKind.NS) {
                values.add(ExternalDomainNameUtil.normalizeDomain(data));
            } else if (kind == RecordKind.A || kind == RecordKind.AAAA) {
                values.add(kind == RecordKind.AAAA ? normalizeIpv6(data) : data.trim());
            } else {
                values.add(parseTxtData(data));
            }
        }
    }

    static String parseTxtData(String data) {
        if (data == null || data.isBlank()) {
            return "";
        }
        String trimmed = data.trim();
        if (!trimmed.startsWith("\"")) {
            return trimmed;
        }
        StringBuilder builder = new StringBuilder();
        int index = 0;
        while (index < trimmed.length()) {
            if (trimmed.charAt(index) != '"') {
                index++;
                continue;
            }
            index++;
            int start = index;
            while (index < trimmed.length() && trimmed.charAt(index) != '"') {
                index++;
            }
            builder.append(trimmed, start, index);
            if (index < trimmed.length()) {
                index++;
            }
        }
        return builder.toString().trim();
    }

    public static boolean nsMatchesExpected(List<String> actualNs, List<String> expectedNs) {
        if (expectedNs == null || expectedNs.isEmpty()) {
            return false;
        }
        if (actualNs == null || actualNs.isEmpty()) {
            return false;
        }
        List<String> normalizedActual = actualNs.stream()
                .map(ExternalDomainNameUtil::normalizeDomain)
                .map(s -> s.endsWith(".") ? s.substring(0, s.length() - 1) : s)
                .toList();
        for (String expected : expectedNs) {
            String exp = ExternalDomainNameUtil.normalizeDomain(expected);
            for (String actual : normalizedActual) {
                if (actual.equals(exp)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean txtContainsValue(List<String> txtValues, String expected) {
        if (expected == null || expected.isBlank()) {
            return false;
        }
        String normalizedExpected = expected.trim().toLowerCase(Locale.ROOT);
        if (txtValues == null || txtValues.isEmpty()) {
            return false;
        }
        for (String value : txtValues) {
            if (value != null && value.trim().toLowerCase(Locale.ROOT).equals(normalizedExpected)) {
                return true;
            }
        }
        return false;
    }
}
