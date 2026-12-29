package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ContentScanRecordVO {
    private Long id;
    private Long subdomainId;
    private Long userId;
    private String username;
    private String fullDomain;
    private String scanUrl;
    private Integer httpStatus;
    private Integer scanResult;
    private Integer keywordHitCount;
    private Integer pageCount;
    private Long trafficBytes;
    private String pageTitle;
    private String plainTextContent;
    private String errorMessage;
    private Integer handled;
    private LocalDateTime handledAt;
    private LocalDateTime scanTime;
    private List<ContentScanHitVO> hits;
}
