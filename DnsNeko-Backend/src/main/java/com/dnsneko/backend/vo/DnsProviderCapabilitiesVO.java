package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.List;

@Data
public class DnsProviderCapabilitiesVO {

    private String provider;

    private String domain;

    private String domainPlanCode;

    private String domainPlanName;

    private Integer minTtl;

    private Integer maxTtl;

    private Integer maxLoadBalance;

    private Integer maxSubdomainLevel;

    private Integer defaultTtl;

    private List<Integer> ttlOptions;

    private List<DnsLineOptionVO> lineOptions;
}
