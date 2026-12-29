package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 域名信息VO
 */
@Data
public class DomainVO {
    
    private Long id;
    
    private String domain;
    
    private String rootDomain;
    
    private Integer status;
    
    private String applyReason; // Apply reason (admin only)
    
    private String userRemark; // User remark (user can edit)
    
    private String notice; // Subdomain notice/warning
    
    private Integer rootStatus; // 0: Enable, 1: Disable
    
    private String rootNotice; // Root domain notice
    
    private Integer allowOperation; // Root domain allow operation setting

    private String dnsProvider;

    private String providerPlanCode;

    private String providerPlanName;

    private Integer providerMinTtl;

    private Integer providerMaxTtl;

    private Integer providerMaxLoadBalance;

    private Integer providerMaxSubdomainLevel;

    private Integer providerDefaultTtl;

    private String providerCapabilitySnapshot;
    
    private LocalDateTime createTime;
    
    private LocalDateTime expireTime;

    private Boolean expired;

    private String expiredNotice;
    
    private Integer registerDuration;
    
    private Integer renewDays;

    private Long recordCount;

    /** internal / external */
    private String domainType;

    /** 外部域名 NS 状态：0-异常, 1-正常 */
    private Integer nsStatus;

    /** 注册层级：0-免费, 1-高级 */
    private Integer registerTier;
}
