package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DnsApiDomainVO {

    private Long id;

    private String domain;

    private String rootDomain;

    private Integer status;

    private String userRemark;

    private String notice;

    private Integer rootStatus;

    private String rootNotice;

    private Integer allowOperation;

    private LocalDateTime createTime;

    private LocalDateTime expireTime;

    private Boolean expired;

    private String expiredNotice;

    private Integer registerDuration;

    private Integer renewDays;

    private Long recordCount;

    /** internal / external */
    private String domainType;

    /** 外部域名 NS 状态：0-异常, 1-正常；站内域名为 null */
    private Integer nsStatus;
}
