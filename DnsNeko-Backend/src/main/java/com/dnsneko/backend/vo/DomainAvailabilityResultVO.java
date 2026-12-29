package com.dnsneko.backend.vo;

import lombok.Data;

@Data
public class DomainAvailabilityResultVO {

    private Long rootDomainId;

    private String rootDomain;

    private String fullDomain;

    private Boolean available;

    private String reason;

    private Integer allowRegister;

    /** 注册层级：0-免费, 1-高级 */
    private Integer registerTier;

    private Integer registerDuration;

    private Integer renewDays;
}
