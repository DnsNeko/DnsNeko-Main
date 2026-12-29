package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ContentReviewTaskVO {
    private Long id;
    private Long subdomainId;
    private String fullDomain;
    private Boolean nsTask;
    private String targetPrefixes;
    private String currentUrl;
    private Integer taskStatus;
    private Integer scannedPages;
    private Long scannedBytes;
    private LocalDateTime queuedAt;
    private LocalDateTime nextScanAt;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private String lastError;
    private Long elapsedSeconds;
}
