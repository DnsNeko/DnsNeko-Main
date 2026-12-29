package com.dnsneko.backend.service;

import com.dnsneko.backend.vo.DnsLineOptionVO;
import com.dnsneko.backend.vo.DnsProviderCapabilitiesVO;
import com.dnsneko.backend.vo.TencentCloudDomainSummaryVO;
import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.exception.TencentCloudSDKException;
import com.tencentcloudapi.common.profile.ClientProfile;
import com.tencentcloudapi.dnspod.v20210323.DnspodClient;
import com.tencentcloudapi.dnspod.v20210323.models.CreateRecordRequest;
import com.tencentcloudapi.dnspod.v20210323.models.CreateRecordResponse;
import com.tencentcloudapi.dnspod.v20210323.models.CreateDomainRequest;
import com.tencentcloudapi.dnspod.v20210323.models.CreateDomainResponse;
import com.tencentcloudapi.dnspod.v20210323.models.CreateSubdomainValidateTXTValueRequest;
import com.tencentcloudapi.dnspod.v20210323.models.CreateSubdomainValidateTXTValueResponse;
import com.tencentcloudapi.dnspod.v20210323.models.DeleteRecordRequest;
import com.tencentcloudapi.dnspod.v20210323.models.DescribeDomainListRequest;
import com.tencentcloudapi.dnspod.v20210323.models.DescribeDomainListResponse;
import com.tencentcloudapi.dnspod.v20210323.models.DescribeRecordListRequest;
import com.tencentcloudapi.dnspod.v20210323.models.DescribeRecordListResponse;
import com.tencentcloudapi.dnspod.v20210323.models.DescribeRecordLineListRequest;
import com.tencentcloudapi.dnspod.v20210323.models.DescribeRecordLineListResponse;
import com.tencentcloudapi.dnspod.v20210323.models.DescribeSubdomainValidateStatusRequest;
import com.tencentcloudapi.dnspod.v20210323.models.DescribeSubdomainValidateStatusResponse;
import com.tencentcloudapi.dnspod.v20210323.models.DescribeSubdomainAnalyticsRequest;
import com.tencentcloudapi.dnspod.v20210323.models.DescribeSubdomainAnalyticsResponse;
import com.tencentcloudapi.dnspod.v20210323.models.DomainListItem;
import com.tencentcloudapi.dnspod.v20210323.models.LineInfo;
import com.tencentcloudapi.dnspod.v20210323.models.ModifyRecordStatusRequest;
import com.tencentcloudapi.dnspod.v20210323.models.ModifyRecordRequest;
import com.tencentcloudapi.dnspod.v20210323.models.RecordListItem;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Slf4j
@Service
public class TencentCloudDnsService {

    private static final String REGION = "";

    public DnspodClient createClient(String secretId, String secretKey) {
        Credential credential = new Credential(secretId, secretKey);
        ClientProfile clientProfile = new ClientProfile();
        clientProfile.setSignMethod(ClientProfile.SIGN_TC3_256);
        return new DnspodClient(credential, REGION, clientProfile);
    }

    public void testConnection(String secretId, String secretKey) throws TencentCloudSDKException {
        DescribeDomainListRequest request = new DescribeDomainListRequest();
        request.setOffset(0L);
        request.setLimit(1L);
        createClient(secretId, secretKey).DescribeDomainList(request);
    }

    public DescribeDomainListResponse listDomains(String secretId, String secretKey, Long page, Long size) throws TencentCloudSDKException {
        DescribeDomainListRequest request = new DescribeDomainListRequest();
        request.setOffset(Math.max(0L, (page - 1) * size));
        request.setLimit(size);
        return createClient(secretId, secretKey).DescribeDomainList(request);
    }

    public boolean domainExists(String secretId, String secretKey, String domain) throws TencentCloudSDKException {
        DescribeDomainListRequest request = new DescribeDomainListRequest();
        request.setKeyword(domain);
        request.setOffset(0L);
        request.setLimit(3000L);
        DescribeDomainListResponse response = createClient(secretId, secretKey).DescribeDomainList(request);
        if (response.getDomainList() == null) {
            return false;
        }
        for (DomainListItem item : response.getDomainList()) {
            if (item != null && domain.equalsIgnoreCase(item.getName())) {
                return true;
            }
        }
        return false;
    }

    public void addDomain(String secretId, String secretKey, String domain) throws TencentCloudSDKException {
        CreateDomainRequest request = new CreateDomainRequest();
        request.setDomain(domain);
        createClient(secretId, secretKey).CreateDomain(request);
    }

    public CreateDomainResponse addDomainZone(String secretId, String secretKey, String domain, Boolean transferSubDomain) throws TencentCloudSDKException {
        CreateDomainRequest request = new CreateDomainRequest();
        request.setDomain(domain);
        request.setIsMark("no");
        request.setTransferSubDomain(transferSubDomain);
        return createClient(secretId, secretKey).CreateDomain(request);
    }

    public CreateSubdomainValidateTXTValueResponse createSubdomainValidateTxtValue(String secretId, String secretKey, String domainZone) throws TencentCloudSDKException {
        CreateSubdomainValidateTXTValueRequest request = new CreateSubdomainValidateTXTValueRequest();
        request.setDomainZone(domainZone);
        return createClient(secretId, secretKey).CreateSubdomainValidateTXTValue(request);
    }

    public DescribeSubdomainValidateStatusResponse describeSubdomainValidateStatus(String secretId, String secretKey, String domainZone) throws TencentCloudSDKException {
        DescribeSubdomainValidateStatusRequest request = new DescribeSubdomainValidateStatusRequest();
        request.setDomainZone(domainZone);
        return createClient(secretId, secretKey).DescribeSubdomainValidateStatus(request);
    }

    public String findExistingRecordId(String secretId, String secretKey, String domainName, String rr, String type, String value, String line) throws TencentCloudSDKException {
        DescribeRecordListRequest request = new DescribeRecordListRequest();
        request.setDomain(domainName);
        request.setSubdomain(rr);
        request.setRecordType(type);
        request.setOffset(0L);
        request.setLimit(3000L);
        DescribeRecordListResponse response;
        try {
            response = createClient(secretId, secretKey).DescribeRecordList(request);
        } catch (TencentCloudSDKException e) {
            if (e.getMessage() != null && e.getMessage().contains("No records on the list")) {
                return null;
            }
            throw e;
        }
        if (response.getRecordList() == null) {
            return null;
        }
        String expectedLine = normalizeLineName(line);
        for (RecordListItem item : response.getRecordList()) {
            if (item == null) {
                continue;
            }
            if (!type.equalsIgnoreCase(item.getType())) {
                continue;
            }
            if (!value.equals(item.getValue())) {
                continue;
            }
            if (expectedLine != null && item.getLine() != null && !expectedLine.equalsIgnoreCase(item.getLine())) {
                continue;
            }
            return item.getRecordId() == null ? null : String.valueOf(item.getRecordId());
        }
        return null;
    }

    public int countRecordsByPrefix(String secretId, String secretKey, String domainName, String rr, String type) throws TencentCloudSDKException {
        DescribeRecordListRequest request = new DescribeRecordListRequest();
        request.setDomain(domainName);
        request.setSubdomain(rr);
        request.setRecordType(type);
        request.setOffset(0L);
        request.setLimit(3000L);
        DescribeRecordListResponse response;
        try {
            response = createClient(secretId, secretKey).DescribeRecordList(request);
        } catch (TencentCloudSDKException e) {
            if (e.getMessage() != null && e.getMessage().contains("No records on the list")) {
                return 0;
            }
            throw e;
        }
        if (response.getRecordList() == null) {
            return 0;
        }
        int count = 0;
        for (RecordListItem item : response.getRecordList()) {
            if (item == null) {
                continue;
            }
            if (type.equalsIgnoreCase(item.getType())) {
                count++;
            }
        }
        return count;
    }

    public List<TencentCloudDomainSummaryVO> toDomainSummaries(DescribeDomainListResponse response) {
        if (response == null || response.getDomainList() == null) {
            return Collections.emptyList();
        }
        List<TencentCloudDomainSummaryVO> result = new ArrayList<>();
        for (DomainListItem item : response.getDomainList()) {
            TencentCloudDomainSummaryVO vo = new TencentCloudDomainSummaryVO();
            vo.setDomainId(item.getDomainId());
            vo.setDomainName(item.getName());
            vo.setStatus(item.getStatus());
            vo.setDefaultTtl(item.getTTL() == null ? null : item.getTTL().intValue());
            vo.setGrade(item.getGrade());
            vo.setGradeTitle(item.getGradeTitle());
            vo.setRecordCount(item.getRecordCount() == null ? null : item.getRecordCount().intValue());
            result.add(vo);
        }
        return result;
    }

    public DnsProviderCapabilitiesVO describeCapabilities(String secretId, String secretKey, String domain) throws TencentCloudSDKException {
        DescribeDomainListRequest request = new DescribeDomainListRequest();
        request.setKeyword(domain);
        request.setOffset(0L);
        request.setLimit(3000L);
        DescribeDomainListResponse response = createClient(secretId, secretKey).DescribeDomainList(request);
        DomainListItem matched = null;
        if (response.getDomainList() != null) {
            for (DomainListItem item : response.getDomainList()) {
                if (domain.equalsIgnoreCase(item.getName())) {
                    matched = item;
                    break;
                }
            }
        }
        if (matched == null) {
            return null;
        }
        DnsProviderCapabilitiesVO capabilities = new DnsProviderCapabilitiesVO();
        capabilities.setProvider("tencentcloud");
        capabilities.setDomain(matched.getName());
        capabilities.setDomainPlanCode(matched.getGrade());
        capabilities.setDomainPlanName(matched.getGradeTitle());
        capabilities.setDefaultTtl(matched.getTTL() == null ? defaultTtlByGrade(matched.getGrade()) : matched.getTTL().intValue());
        capabilities.setMinTtl(minTtlByGrade(matched.getGrade()));
        capabilities.setMaxTtl(604800);
        capabilities.setMaxLoadBalance(maxLoadBalanceByGrade(matched.getGrade()));
        capabilities.setMaxSubdomainLevel(maxSubdomainLevelByGrade(matched.getGrade()));
        capabilities.setTtlOptions(buildTtlOptions(capabilities.getMinTtl(), capabilities.getDefaultTtl()));
        capabilities.setLineOptions(describeLineOptions(secretId, secretKey, matched.getName(), matched.getGrade(), matched.getDomainId()));
        return capabilities;
    }

    public List<DnsLineOptionVO> describeLineOptions(String secretId, String secretKey, String domain, String domainGrade, Long domainId) throws TencentCloudSDKException {
        DescribeRecordLineListRequest request = new DescribeRecordLineListRequest();
        request.setDomain(domain);
        request.setDomainGrade(domainGrade);
        request.setDomainId(domainId);
        DescribeRecordLineListResponse response = createClient(secretId, secretKey).DescribeRecordLineList(request);
        if (response == null || response.getLineList() == null) {
            return Collections.emptyList();
        }
        List<DnsLineOptionVO> options = new ArrayList<>();
        for (LineInfo item : response.getLineList()) {
            if (item == null || item.getName() == null || item.getName().isBlank()) {
                continue;
            }
            DnsLineOptionVO option = new DnsLineOptionVO();
            option.setLabel(item.getName());
            option.setValue(item.getName());
            option.setCategory(null);
            option.setAvailable(true);
            option.setPlanCode(item.getLineId());
            options.add(option);
        }
        return options;
    }

    public DescribeSubdomainAnalyticsResponse describeSubdomainAnalytics(String secretId, String secretKey, String domain, String subdomain, String startDate, String endDate, String dnsFormat) throws TencentCloudSDKException {
        DescribeSubdomainAnalyticsRequest request = new DescribeSubdomainAnalyticsRequest();
        request.setDomain(domain);
        request.setSubdomain(subdomain);
        request.setStartDate(startDate);
        request.setEndDate(endDate);
        request.setDnsFormat(dnsFormat);
        return createClient(secretId, secretKey).DescribeSubdomainAnalytics(request);
    }

    public String addDomainRecord(String secretId, String secretKey, String domainName, String rr, String type, String value, Long ttl, Integer priority, String line) throws TencentCloudSDKException {
        CreateRecordRequest request = new CreateRecordRequest();
        request.setDomain(domainName);
        request.setSubDomain(rr);
        request.setRecordType(type);
        request.setValue(value);
        request.setTTL(ttl);
        request.setRecordLine(normalizeLineName(line));
        request.setStatus("ENABLE");
        applyMxOrWeight(request, type, priority);
        CreateRecordResponse response = createClient(secretId, secretKey).CreateRecord(request);
        return String.valueOf(response.getRecordId());
    }

    public void updateDomainRecord(String secretId, String secretKey, String domainName, String recordId, String rr, String type, String value, Long ttl, Integer priority, String line) throws TencentCloudSDKException {
        ModifyRecordRequest request = new ModifyRecordRequest();
        request.setRecordId(Long.parseLong(recordId));
        request.setDomain(domainName);
        request.setSubDomain(rr);
        request.setRecordType(type);
        request.setValue(value);
        request.setTTL(ttl);
        request.setRecordLine(normalizeLineName(line));
        request.setStatus("ENABLE");
        applyMxOrWeight(request, type, priority);
        createClient(secretId, secretKey).ModifyRecord(request);
    }

    public void deleteDomainRecord(String secretId, String secretKey, String domainName, String recordId) throws TencentCloudSDKException {
        DeleteRecordRequest request = new DeleteRecordRequest();
        request.setDomain(domainName);
        request.setRecordId(Long.parseLong(recordId));
        createClient(secretId, secretKey).DeleteRecord(request);
    }

    public void setDomainRecordStatus(String secretId, String secretKey, String domainName, String recordId, boolean enable) throws TencentCloudSDKException {
        ModifyRecordStatusRequest request = new ModifyRecordStatusRequest();
        request.setDomain(domainName);
        request.setRecordId(Long.parseLong(recordId));
        request.setStatus(enable ? "ENABLE" : "DISABLE");
        createClient(secretId, secretKey).ModifyRecordStatus(request);
    }

    private void applyMxOrWeight(CreateRecordRequest request, String type, Integer priority) {
        if ("MX".equalsIgnoreCase(type) || "HTTPS".equalsIgnoreCase(type) || "SVCB".equalsIgnoreCase(type)) {
            request.setMX(priority == null ? 10L : priority.longValue());
        }
    }

    private void applyMxOrWeight(ModifyRecordRequest request, String type, Integer priority) {
        if ("MX".equalsIgnoreCase(type) || "HTTPS".equalsIgnoreCase(type) || "SVCB".equalsIgnoreCase(type)) {
            request.setMX(priority == null ? 10L : priority.longValue());
        }
    }

    private List<Integer> buildTtlOptions(Integer minTtl, Integer defaultTtl) {
        Set<Integer> ttlSet = new LinkedHashSet<>(Arrays.asList(1, 60, 300, 600, 1800, 3600, 86400));
        ttlSet.add(minTtl);
        ttlSet.add(defaultTtl);
        List<Integer> result = new ArrayList<>();
        for (Integer ttl : ttlSet) {
            if (ttl != null && ttl >= minTtl) {
                result.add(ttl);
            }
        }
        Collections.sort(result);
        return result;
    }

    private Integer minTtlByGrade(String grade) {
        String normalized = normalizeGrade(grade);
        if (isUltimateGrade(normalized)) {
            return 1;
        }
        if (normalized.contains("ENTERPRISE")) {
            return 60;
        }
        if (normalized.contains("PRO")) {
            return 120;
        }
        return 600;
    }

    private Integer maxLoadBalanceByGrade(String grade) {
        String normalized = normalizeGrade(grade);
        if (isUltimateGrade(normalized) || normalized.contains("ENTERPRISE") || normalized.contains("PRO")) {
            return 100;
        }
        return 10;
    }

    private Integer maxSubdomainLevelByGrade(String grade) {
        String normalized = normalizeGrade(grade);
        if (isUltimateGrade(normalized)) {
            return 50;
        }
        if (normalized.contains("ENTERPRISE")) {
            return 30;
        }
        if (normalized.contains("PRO")) {
            return 20;
        }
        return 5;
    }

    private Integer defaultTtlByGrade(String grade) {
        return minTtlByGrade(grade);
    }

    private boolean isUltimateGrade(String normalizedGrade) {
        return normalizedGrade.contains("ULTIMATE") || normalizedGrade.contains("ULTRA") || normalizedGrade.contains("PLUS");
    }

    private String normalizeLineName(String line) {
        if (line == null || line.isBlank() || "default".equalsIgnoreCase(line)) {
            return "默认";
        }
        return switch (line.toLowerCase(Locale.ROOT)) {
            case "oversea" -> "境外";
            case "internal" -> "境内";
            case "telecom" -> "电信";
            case "unicom" -> "联通";
            case "mobile" -> "移动";
            default -> line;
        };
    }

    private String normalizeGrade(String grade) {
        return grade == null ? "" : grade.toUpperCase(Locale.ROOT);
    }
}
