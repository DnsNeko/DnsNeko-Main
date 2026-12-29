package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 根域名表
 */
@Data
@TableName("root_domain")
public class RootDomain {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String domain;

    private Long accountId; // Linked DnsProviderAccount ID

    private Integer type; // 1: Public, 2: Private

    // Deprecated: use accountId instead
    private String dnsProvider;
    // Deprecated: use accountId instead
    private String apiConfig;

    private Integer status;

    private Integer allowRegister;

    private Integer allowOperation;

    private Integer allowTransfer;

    /** 允许自助验证：0-禁止, 1-允许 */
    private Integer allowSelfServiceVerification;

    private Integer isHidden;

    private Integer displayOrder;

    private String introduction;

    private String notice;

    private String remark;

    private String providerPlanCode;

    private String providerPlanName;

    private Integer providerMinTtl;

    private Integer providerMaxTtl;

    private Integer providerMaxLoadBalance;

    private Integer providerMaxSubdomainLevel;

    private Integer providerDefaultTtl;

    private String providerCapabilitySnapshot;

    private Integer transferStatus;

    private String transferSnapshot;

    /** 注册层级：0-免费, 1-高级 */
    private Integer registerTier;

    private Integer registerDuration; // Years

    private Integer renewDays; // Days before expiration to allow renewal

    private String nsServers;

    @TableField(exist = false)
    private Long subdomainCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
