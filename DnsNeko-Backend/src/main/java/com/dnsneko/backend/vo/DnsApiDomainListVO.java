package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DnsApiDomainListVO {

    private Long id;

    private String domain;

    private Integer status;

    private Boolean expired;

    private LocalDateTime expireTime;

    private Long recordCount;

    /** internal / external */
    private String domainType;

    /** 外部域名 NS 状态：0-异常, 1-正常；站内域名为 null */
    private Integer nsStatus;
}
