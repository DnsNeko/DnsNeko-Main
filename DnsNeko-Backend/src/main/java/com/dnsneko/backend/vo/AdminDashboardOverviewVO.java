package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class AdminDashboardOverviewVO {

    private Long totalUsers;
    private Long normalUsers;
    private Long abnormalUsers;
    private Long totalSubdomains;
    private Long normalSubdomains;
    private Long abnormalSubdomains;
    private Long totalDnsRecords;
    private Long totalRootDomains;
    private Long pendingTickets;
    private Long pendingAudits;
    private Integer totalGeoPoints;
    private Integer resolvedIpCount;
    private Integer totalIspCount;
    private Integer totalMappedDomains;
    private LocalDateTime lastUpdatedAt;
    private LocalDateTime nextUpdatedAt;
    private Integer latestTaskStatus;
    private String latestTaskMessage;
    private Double latestProgressPercent;
    private List<GeoPointVO> geoPoints = new ArrayList<>();
    private List<NsHubPointVO> nsHubPoints = new ArrayList<>();
    private List<String> logs = new ArrayList<>();

    @Data
    public static class NsHubPointVO {
        private String id;
        private String hostname;
        private String name;
        private String country;
        private String province;
        private String city;
        private String isp;
        private Double lon;
        private Double lat;
        private List<String> rootDomains = new ArrayList<>();
    }

    @Data
    public static class GeoPointVO {
        private String id;
        private String name;
        private String country;
        private String province;
        private String city;
        private String isp;
        private Double lon;
        private Double lat;
        private Integer ipCount;
        private Integer domainCount;
        private List<String> domainSamples = new ArrayList<>();
        private Integer websiteRecordCount;
        private Integer mailRecordCount;
        private Integer txtRecordCount;
        private Integer nsRecordCount;
        private Integer otherRecordCount;
    }
}
