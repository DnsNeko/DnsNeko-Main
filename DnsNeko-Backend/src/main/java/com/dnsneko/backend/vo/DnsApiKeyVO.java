package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DnsApiKeyVO {

    private Boolean systemEnabled;

    private Boolean userEnabled;

    private Boolean hasApiKey;

    private String keyPrefix;

    private String plainApiKey;

    private Integer accountLimit;

    private Integer ipLimit;

    private Integer windowSeconds;

    private LocalDateTime lastUsedAt;

    private String lastUsedIp;
}
