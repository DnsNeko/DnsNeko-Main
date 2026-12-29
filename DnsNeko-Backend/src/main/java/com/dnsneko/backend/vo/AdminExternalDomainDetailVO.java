package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminExternalDomainDetailVO {

    private Long id;
    private String domain;
    private String fullDomain;
    private Integer status;
    private Integer nsStatus;
    private String notice;
    private String dnsProvider = "powerdns";
    private Integer providerMinTtl = 1;
    private Integer providerMaxTtl = 864000;
    private Integer providerDefaultTtl = 600;
    private Integer providerMaxLoadBalance = 100;
    private Integer providerMaxSubdomainLevel = 100;
    private String providerCapabilitySnapshot;
    private LocalDateTime createdAt;
}
