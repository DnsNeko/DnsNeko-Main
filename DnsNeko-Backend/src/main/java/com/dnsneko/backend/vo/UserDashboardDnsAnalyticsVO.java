package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.List;

@Data
public class UserDashboardDnsAnalyticsVO {
    private Long subdomainId;
    private String domain;
    private String startDate;
    private String endDate;
    private Long total;
    private List<PointVO> points;

    @Data
    public static class PointVO {
        private String date;
        private Long value;
    }
}
