package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AdminStatisticsVO {

    private Overview overview = new Overview();
    private List<NameValueItem> userStatusDistribution = new ArrayList<>();
    private List<NameValueItem> userRestrictionDistribution = new ArrayList<>();
    private List<NameValueItem> subdomainStatusDistribution = new ArrayList<>();
    private List<NameValueItem> rootDomainProviderDistribution = new ArrayList<>();
    private List<NameValueItem> rootDomainTypeDistribution = new ArrayList<>();
    private List<NameValueItem> dnsRecordTypeDistribution = new ArrayList<>();
    private List<NameValueItem> dnsRecordSyncDistribution = new ArrayList<>();
    private List<NameValueItem> ticketStatusDistribution = new ArrayList<>();
    private List<NameValueItem> ticketPriorityDistribution = new ArrayList<>();
    private List<NameValueItem> messageTypeDistribution = new ArrayList<>();
    private List<NameValueItem> contentReviewTaskStatusDistribution = new ArrayList<>();
    private List<NameValueItem> contentScanResultDistribution = new ArrayList<>();
    private List<NameValueItem> domainTransferStatusDistribution = new ArrayList<>();
    private List<NameValueItem> loginResultDistribution = new ArrayList<>();
    private List<TrendItem> userRegistrationTrend = new ArrayList<>();
    private List<TrendItem> subdomainCreationTrend = new ArrayList<>();
    private List<TrendItem> ticketCreationTrend = new ArrayList<>();
    private List<TrendItem> contentScanTrend = new ArrayList<>();

    @Data
    public static class Overview {
        private Long totalUsers;
        private Long twoFactorEnabledUsers;
        private Long restrictedUsers;
        private Long totalSubdomains;
        private Long expiringSoonSubdomains;
        private Long totalDnsRecords;
        private Long enabledDnsRecords;
        private Long totalRootDomains;
        private Long enabledRootDomains;
        private Long totalTickets;
        private Long urgentTickets;
        private Long totalMessages;
        private Long publishedMessages;
        private Long totalContentReviewTasks;
        private Long pendingContentReviewTasks;
        private Long totalContentScanRecords;
        private Long unhandledRiskScans;
        private Long totalAbuseReports;
        private Long totalTransfers;
        private Long activeTransfers;
        private Long totalLoginLogs;
        private Long failedLoginCount;
        private Long unreadUserMessages;
    }

    @Data
    public static class NameValueItem {
        private String name;
        private Long value;

        public NameValueItem() {
        }

        public NameValueItem(String name, Long value) {
            this.name = name;
            this.value = value;
        }
    }

    @Data
    public static class TrendItem {
        private String date;
        private Long value;

        public TrendItem() {
        }

        public TrendItem(String date, Long value) {
            this.date = date;
            this.value = value;
        }
    }
}
