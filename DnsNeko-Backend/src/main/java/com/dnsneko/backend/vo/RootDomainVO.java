package com.dnsneko.backend.vo;

import lombok.Data;

/**
 * 根域名VO
 */
@Data
public class RootDomainVO {
    
    private Long id;
    
    private String domain;
    
    private String introduction;
    
    private String remark;
    
    private Integer status;
    
    private Integer allowRegister; // 0: Disable, 1: Enable

    private String dnsProvider;

    private String providerPlanCode;

    private String providerPlanName;

    private Integer providerMinTtl;

    private Integer providerMaxTtl;

    private Integer providerMaxLoadBalance;

    private Integer providerMaxSubdomainLevel;

    private Integer providerDefaultTtl;

    private String providerCapabilitySnapshot;
    
    private Integer registerDuration;
    
    private Integer renewDays;

    /** 注册层级：0-免费, 1-高级 */
    private Integer registerTier;
}
