package com.dnsneko.backend.vo;

import lombok.Data;

/**
 * 后台仪表盘统计VO
 */
@Data
public class AdminDashboardStatsVO {
    // 用户统计
    private Long totalUsers;
    private Long normalUsers;
    private Long abnormalUsers; // 冻结+封禁

    // 域名统计
    private Long totalSubdomains;
    private Long normalSubdomains;
    private Long abnormalSubdomains; // 禁止操作+冻结+封禁

    // 其他统计
    private Long totalDnsRecords;
    private Long totalRootDomains;
    private Long pendingTickets;
    private Long pendingAudits;
}
