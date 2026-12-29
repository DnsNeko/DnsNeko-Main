package com.dnsneko.backend.dto;

import lombok.Data;

import java.util.List;

@Data
public class ContentReviewSettingsUpdateRequest {
    private Integer scanTimeoutSeconds;
    private Integer passRecordRetentionPerSubdomain;
    private Integer scanMode;
    private Integer nsScanMode;
    private Integer nsCrtRequestMode;
    private List<String> subdomainPrefixes;
    private Integer operationDelaySeconds;
    private Integer nsOperationDelayMinutes;
    private Integer nsDelayedRescanEnabled;
    private Integer regularDelayedRescanEnabled;
    private Integer nsCrtProxyEnabled;
    private Integer nsCrtRetryCount;
    private Integer nsCrtMaxDomainCount;
    private Integer minTaskCount;
    private Integer minTaskIntervalSeconds;
    private List<String> autoScanPaths;
    private Integer suspiciousKeywordThreshold;
    private Integer violationKeywordThreshold;
    private Integer violationAction;
    private Integer redirectFollowEnabled;
    private Integer urlFollowEnabled;
    private Integer maxUrlFollowCount;
    private Integer redirectMaxCount;
    private Integer proxyEnabled;
    private String proxyProvider;
    private String proxyHost;
    private Integer proxyPort;
    private String proxyUsername;
    private String proxyPassword;
    private String keywordsText;
    private String domainWhitelistText;
    private String proxyTestUrl;
    private String crtTestDomain;
}
