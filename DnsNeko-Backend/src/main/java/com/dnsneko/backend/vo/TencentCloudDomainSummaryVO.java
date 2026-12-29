package com.dnsneko.backend.vo;

import lombok.Data;

@Data
public class TencentCloudDomainSummaryVO {

    private Long domainId;

    private String domainName;

    private String status;

    private Integer defaultTtl;

    private String grade;

    private String gradeTitle;

    private Integer recordCount;
}
