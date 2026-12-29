package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ContentReviewStatusVO {
    private Integer scannerEnabled;
    private Integer runtimeStatus;
    private Integer runningTaskCount;
    private Integer pendingTaskCount;
    private Double progressPercent;
    private Long estimatedRemainingSeconds;
    private String currentDomain;
    private String currentUrl;
    private Long recentScannedDomainCount;
    private Long recentScannedPageCount;
    private Long recentPassCount;
    private Long recentErrorCount;
    private Long recentSuspiciousCount;
    private Long recentViolationCount;
    private Long recentTrafficBytes;
    private List<Map<String, Object>> statistics;
    private List<ContentReviewTaskVO> tasks;
}
