package com.dnsneko.backend.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台子域名列表VO
 */
@Data
public class AdminSubdomainVO {
    private Long id;
    private Long userId;
    private String username;
    private String email;
    private String fullDomain;
    private String rootDomain;
    private Integer status;
    private String notice;
    
    private Integer rootStatus;
    private String rootNotice;
    private Integer allowOperation;
    private Integer allowRegister;
    private Integer allowTransfer;
    private Integer recordCount;

    private String dnsProvider;

    private String providerPlanCode;

    private String providerPlanName;

    private Integer providerMinTtl;

    private Integer providerMaxTtl;

    private Integer providerMaxLoadBalance;

    private Integer providerMaxSubdomainLevel;

    private Integer providerDefaultTtl;

    private String providerCapabilitySnapshot;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime registerTime;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime expireTime;

    private Boolean expired;

    private String expiredNotice;

    /** 注册层级：0-免费, 1-高级 */
    private Integer registerTier;
}
