package com.dnsneko.backend.vo;

import lombok.Data;

@Data
public class UserDashboardDnsAnalyticsDomainVO {
    private Long id;
    private String domain;
    private Boolean supported;
}
