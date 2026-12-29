package com.dnsneko.backend.service;

import com.aliyun.alidns20150109.Client;
import com.aliyun.alidns20150109.models.*;
import com.aliyun.teaopenapi.models.Config;
import com.dnsneko.backend.vo.DnsLineOptionVO;
import com.dnsneko.backend.vo.DnsProviderCapabilitiesVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.lang.reflect.Method;
import java.util.Set;

@Slf4j
@Service
public class AliyunDnsService {

    /**
     * Initialize Aliyun DNS Client
     */
    public Client createClient(String accessKeyId, String accessKeySecret) throws Exception {
        Config config = new Config()
                .setAccessKeyId(accessKeyId)
                .setAccessKeySecret(accessKeySecret);
        // Default endpoint
        config.endpoint = "alidns.aliyuncs.com";
        return new Client(config);
    }

    /**
     * Test connection and list domains (simplified for verification)
     */
    public void testConnection(String accessKeyId, String accessKeySecret) throws Exception {
        Client client = createClient(accessKeyId, accessKeySecret);
        DescribeDomainsRequest request = new DescribeDomainsRequest();
        request.setPageSize(1L); // Minimal request to verify auth
        client.describeDomains(request);
    }

    /**
     * List all domains under the account
     */
    public DescribeDomainsResponseBody listDomains(String accessKeyId, String accessKeySecret, Long pageNumber, Long pageSize) throws Exception {
        Client client = createClient(accessKeyId, accessKeySecret);
        long safePageNumber = pageNumber == null || pageNumber < 1 ? 1L : pageNumber;
        long safePageSize = pageSize == null ? 20L : Math.max(1L, Math.min(pageSize, 100L));
        DescribeDomainsRequest request = new DescribeDomainsRequest()
                .setPageNumber(safePageNumber)
                .setPageSize(safePageSize);
        DescribeDomainsResponse response = client.describeDomains(request);
        return response.getBody();
    }

    public boolean domainExists(String accessKeyId, String accessKeySecret, String domainName) throws Exception {
        DescribeDomainsResponseBody response = listDomains(accessKeyId, accessKeySecret, 1L, 100L);
        if (response == null || response.getDomains() == null || response.getDomains().getDomain() == null) {
            return false;
        }
        for (DescribeDomainsResponseBody.DescribeDomainsResponseBodyDomainsDomain item : response.getDomains().getDomain()) {
            if (item != null && domainName.equalsIgnoreCase(item.getDomainName())) {
                return true;
            }
        }
        return false;
    }

    public void addDomain(String accessKeyId, String accessKeySecret, String domainName) throws Exception {
        Client client = createClient(accessKeyId, accessKeySecret);
        AddDomainRequest request = new AddDomainRequest()
                .setDomainName(domainName);
        client.addDomain(request);
    }

    public GetTxtRecordForVerifyResponseBody getTxtRecordForVerify(String accessKeyId, String accessKeySecret, String domainName) throws Exception {
        Client client = createClient(accessKeyId, accessKeySecret);
        GetTxtRecordForVerifyRequest request = new GetTxtRecordForVerifyRequest()
                .setDomainName(domainName)
                .setType("ADD_SUB_DOMAIN")
                .setLang("zh");
        return client.getTxtRecordForVerify(request).getBody();
    }

    public String findExistingRecordId(String accessKeyId, String accessKeySecret, String domainName, String rr, String type, String value, String line) throws Exception {
        Client client = createClient(accessKeyId, accessKeySecret);
        DescribeDomainRecordsRequest request = new DescribeDomainRecordsRequest()
                .setDomainName(domainName)
                .setRRKeyWord(rr)
                .setType(type)
                .setValueKeyWord(value)
                .setPageSize(500L)
                .setPageNumber(1L);
        DescribeDomainRecordsResponseBody body = client.describeDomainRecords(request).getBody();
        List<?> records = extractAliyunRecordList(body);
        if (records == null || records.isEmpty()) {
            return null;
        }
        for (Object record : records) {
            String currentRr = invokeStringGetter(record, "getRR");
            String currentType = invokeStringGetter(record, "getType");
            String currentValue = invokeStringGetter(record, "getValue");
            String currentLine = invokeStringGetter(record, "getLine");
            if (!rr.equalsIgnoreCase(currentRr == null ? "" : currentRr)) {
                continue;
            }
            if (!type.equalsIgnoreCase(currentType == null ? "" : currentType)) {
                continue;
            }
            if (!value.equals(currentValue)) {
                continue;
            }
            if (line != null && currentLine != null && !line.equalsIgnoreCase(currentLine)) {
                continue;
            }
            return invokeStringGetter(record, "getRecordId");
        }
        return null;
    }

    public int countRecordsByPrefix(String accessKeyId, String accessKeySecret, String domainName, String rr, String type) throws Exception {
        Client client = createClient(accessKeyId, accessKeySecret);
        DescribeDomainRecordsRequest request = new DescribeDomainRecordsRequest()
                .setDomainName(domainName)
                .setRRKeyWord(rr)
                .setType(type)
                .setPageSize(500L)
                .setPageNumber(1L);
        DescribeDomainRecordsResponseBody body = client.describeDomainRecords(request).getBody();
        List<?> records = extractAliyunRecordList(body);
        if (records == null || records.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (Object record : records) {
            String currentRr = invokeStringGetter(record, "getRR");
            String currentType = invokeStringGetter(record, "getType");
            if (rr.equalsIgnoreCase(currentRr == null ? "" : currentRr)
                    && type.equalsIgnoreCase(currentType == null ? "" : currentType)) {
                count++;
            }
        }
        return count;
    }

    public DnsProviderCapabilitiesVO describeCapabilities(String accessKeyId, String accessKeySecret, String domainName) throws Exception {
        Client client = createClient(accessKeyId, accessKeySecret);

        DescribeDomainInfoRequest domainInfoRequest = new DescribeDomainInfoRequest()
                .setDomainName(domainName)
                .setNeedDetailAttributes(true);
        DescribeDomainInfoResponseBody domainInfo = client.describeDomainInfo(domainInfoRequest).getBody();
        if (domainInfo == null || domainInfo.getDomainName() == null) {
            return null;
        }

        DescribeDnsProductInstanceResponseBody productInfo = null;
        if (domainInfo.getInstanceId() != null && !domainInfo.getInstanceId().isBlank()) {
            DescribeDnsProductInstanceRequest productRequest = new DescribeDnsProductInstanceRequest()
                    .setInstanceId(domainInfo.getInstanceId());
            productInfo = client.describeDnsProductInstance(productRequest).getBody();
        }

        List<DnsLineOptionVO> lineOptions = buildLineOptions(domainInfo.getRecordLines());
        if (lineOptions.isEmpty()) {
            DescribeSupportLinesRequest linesRequest = new DescribeSupportLinesRequest()
                    .setDomainName(domainName);
            DescribeSupportLinesResponseBody supportLines = client.describeSupportLines(linesRequest).getBody();
            lineOptions = buildSupportLineOptions(supportLines == null ? null : supportLines.getRecordLines());
        }

        Integer minTtl = domainInfo.getMinTtl() == null
                ? inferMinTtl(domainInfo.getVersionCode(), productInfo)
                : Math.toIntExact(domainInfo.getMinTtl());
        Integer maxLoadBalance = inferMaxLoadBalance(domainInfo.getVersionCode(), productInfo);
        Integer maxSubdomainLevel = inferMaxSubdomainLevel(domainInfo.getVersionCode(), productInfo);
        Integer defaultTtl = inferDefaultTtl(domainInfo, minTtl);

        DnsProviderCapabilitiesVO capabilities = new DnsProviderCapabilitiesVO();
        capabilities.setProvider("aliyun");
        capabilities.setDomain(domainInfo.getDomainName());
        capabilities.setDomainPlanCode(domainInfo.getVersionCode());
        capabilities.setDomainPlanName(resolvePlanDisplayName(domainInfo.getVersionCode(), domainInfo.getVersionName()));
        capabilities.setMinTtl(minTtl);
        capabilities.setMaxTtl(604800);
        capabilities.setMaxLoadBalance(maxLoadBalance);
        capabilities.setMaxSubdomainLevel(maxSubdomainLevel);
        capabilities.setDefaultTtl(defaultTtl);
        capabilities.setTtlOptions(buildTtlOptions(domainInfo, minTtl, defaultTtl));
        capabilities.setLineOptions(lineOptions);
        return capabilities;
    }

    /**
     * Add a DNS record
     */
    public String addDomainRecord(String accessKeyId, String accessKeySecret, String domainName, String rr, String type, String value, Long ttl, Integer priority, String line) throws Exception {
        Client client = createClient(accessKeyId, accessKeySecret);
        AddDomainRecordRequest request = new AddDomainRecordRequest()
                .setDomainName(domainName)
                .setRR(rr)
                .setType(type)
                .setValue(value)
                .setTTL(ttl)
                .setLine(line == null ? "default" : line);
        
        if (priority != null) {
            request.setPriority(priority.longValue());
        }
        
        AddDomainRecordResponse response = client.addDomainRecord(request);
        return response.getBody().getRecordId();
    }

    /**
     * Delete a DNS record
     */
    public void deleteDomainRecord(String accessKeyId, String accessKeySecret, String recordId) throws Exception {
        Client client = createClient(accessKeyId, accessKeySecret);
        DeleteDomainRecordRequest request = new DeleteDomainRecordRequest()
                .setRecordId(recordId);
        client.deleteDomainRecord(request);
    }

    /**
     * Update a DNS record
     */
    public void updateDomainRecord(String accessKeyId, String accessKeySecret, String domainName, String recordId, String rr, String type, String value, Long ttl, Integer priority, String line) throws Exception {
        Client client = createClient(accessKeyId, accessKeySecret);
        UpdateDomainRecordRequest request = new UpdateDomainRecordRequest()
                .setRecordId(recordId)
                .setRR(rr)
                .setType(type)
                .setValue(value)
                .setTTL(ttl)
                .setLine(line == null ? "default" : line);
        
        if (priority != null) {
            request.setPriority(priority.longValue());
        }

        client.updateDomainRecord(request);
    }

    /**
     * Set DNS record status (Enable/Disable)
     */
    public void setDomainRecordStatus(String accessKeyId, String accessKeySecret, String recordId, boolean enable) throws Exception {
        Client client = createClient(accessKeyId, accessKeySecret);
        SetDomainRecordStatusRequest request = new SetDomainRecordStatusRequest()
                .setRecordId(recordId)
                .setStatus(enable ? "Enable" : "Disable");
        client.setDomainRecordStatus(request);
    }

    private List<DnsLineOptionVO> buildLineOptions(Object lines) {
        return extractLineOptions(lines);
    }

    private List<?> extractAliyunRecordList(DescribeDomainRecordsResponseBody body) {
        if (body == null) {
            return Collections.emptyList();
        }
        Object domainRecords = invokeGetter(body, "getDomainRecords");
        List<?> recordList = invokeListGetter(domainRecords, "getRecord");
        if (recordList != null) {
            return recordList;
        }
        return invokeListGetter(body, "getRecord");
    }

    private List<DnsLineOptionVO> buildSupportLineOptions(Object lines) {
        return extractLineOptions(lines);
    }

    private List<DnsLineOptionVO> extractLineOptions(Object lines) {
        List<?> rawLines = invokeListGetter(lines, "getRecordLine");
        if (rawLines == null || rawLines.isEmpty()) {
            return Collections.emptyList();
        }
        List<DnsLineOptionVO> result = new ArrayList<>();
        for (Object line : rawLines) {
            DnsLineOptionVO option = new DnsLineOptionVO();
            String lineDisplayName = invokeStringGetter(line, "getLineDisplayName");
            String lineName = invokeStringGetter(line, "getLineName");
            String lineCode = invokeStringGetter(line, "getLineCode");
            String fatherCode = invokeStringGetter(line, "getFatherCode");
            option.setLabel(lineDisplayName != null ? lineDisplayName : lineName);
            option.setValue(lineCode != null ? lineCode : "default");
            option.setCategory(fatherCode);
            option.setAvailable(true);
            result.add(option);
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<?> invokeListGetter(Object target, String methodName) {
        Object value = invokeGetter(target, methodName);
        if (value instanceof List<?>) {
            return (List<?>) value;
        }
        return null;
    }

    private String invokeStringGetter(Object target, String methodName) {
        Object value = invokeGetter(target, methodName);
        return value == null ? null : String.valueOf(value);
    }

    private Object invokeGetter(Object target, String methodName) {
        if (target == null) {
            return null;
        }
        try {
            Method method = target.getClass().getMethod(methodName);
            return method.invoke(target);
        } catch (Exception ignored) {
            return null;
        }
    }

    private List<Integer> buildTtlOptions(DescribeDomainInfoResponseBody domainInfo, Integer minTtl, Integer defaultTtl) {
        Set<Integer> ttlSet = new LinkedHashSet<>(Arrays.asList(1, 60, 300, 600, 1800, 3600, 43200, 86400));
        ttlSet.add(minTtl);
        ttlSet.add(defaultTtl);
        if (domainInfo != null && domainInfo.getAvailableTtls() != null && domainInfo.getAvailableTtls().getAvailableTtl() != null) {
            for (String ttlValue : domainInfo.getAvailableTtls().getAvailableTtl()) {
                if (ttlValue == null) {
                    continue;
                }
                String normalized = ttlValue.replace("[", "").replace("]", "").replace("\"", "");
                String[] parts = normalized.split(",");
                for (String part : parts) {
                    try {
                        ttlSet.add(Integer.parseInt(part.trim()));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        List<Integer> result = new ArrayList<>();
        for (Integer ttl : ttlSet) {
            if (ttl != null && ttl >= minTtl) {
                result.add(ttl);
            }
        }
        Collections.sort(result);
        return result;
    }

    private Integer inferDefaultTtl(DescribeDomainInfoResponseBody domainInfo, Integer minTtl) {
        List<Integer> ttlOptions = buildTtlOptions(domainInfo, minTtl, minTtl);
        return ttlOptions.isEmpty() ? minTtl : ttlOptions.get(0);
    }

    private Integer inferMinTtl(String versionCode, DescribeDnsProductInstanceResponseBody productInfo) {
        if (productInfo != null && productInfo.getTTLMinValue() != null) {
            return Math.toIntExact(productInfo.getTTLMinValue());
        }
        String normalized = normalizeVersionCode(versionCode);
        if (normalized.contains("enterprise_advanced") || normalized.contains("version1")) {
            return 1;
        }
        if (normalized.contains("enterprise") || normalized.contains("standard")) {
            return 60;
        }
        return 600;
    }

    private Integer inferMaxLoadBalance(String versionCode, DescribeDnsProductInstanceResponseBody productInfo) {
        if (productInfo != null && productInfo.getDnsSLBCount() != null) {
            return Math.toIntExact(productInfo.getDnsSLBCount());
        }
        String normalized = normalizeVersionCode(versionCode);
        if (normalized.contains("mianfei") || normalized.contains("free")) {
            return 10;
        }
        return 100;
    }

    private Integer inferMaxSubdomainLevel(String versionCode, DescribeDnsProductInstanceResponseBody productInfo) {
        if (productInfo != null && productInfo.getSubDomainLevel() != null) {
            return Math.toIntExact(productInfo.getSubDomainLevel());
        }
        String normalized = normalizeVersionCode(versionCode);
        if (normalized.contains("mianfei") || normalized.contains("free")) {
            return 5;
        }
        return 20;
    }

    private String resolvePlanDisplayName(String versionCode, String versionName) {
        String normalizedCode = normalizeVersionCode(versionCode);
        String normalizedName = normalizeVersionCode(versionName);
        if (normalizedCode.contains("mianfei") || normalizedCode.contains("free") || normalizedName.contains("free")) {
            return "免费版";
        }
        if (normalizedCode.contains("geren") || normalizedName.contains("personal")) {
            return "个人版";
        }
        if (normalizedCode.contains("biaozhun") || normalizedCode.contains("standard")) {
            return "企业标准版";
        }
        if (normalizedCode.contains("qijian") || normalizedCode.contains("flagship") || normalizedCode.contains("advanced")) {
            return "企业旗舰版";
        }
        if (versionName != null && !versionName.isBlank() && !"Alibaba Cloud DNS".equalsIgnoreCase(versionName.trim())) {
            return versionName.trim();
        }
        if (versionCode != null && !versionCode.isBlank()) {
            return versionCode.trim();
        }
        return "阿里云 DNS";
    }

    private String normalizeVersionCode(String versionCode) {
        return versionCode == null ? "" : versionCode.trim().toLowerCase();
    }
}
