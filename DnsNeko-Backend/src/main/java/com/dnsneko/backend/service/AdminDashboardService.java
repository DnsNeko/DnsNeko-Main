package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.entity.*;
import com.dnsneko.backend.mapper.*;
import com.dnsneko.backend.vo.AdminDashboardOverviewVO;
import com.dnsneko.backend.vo.AdminDashboardStatsVO;
import com.dnsneko.backend.vo.AdminStatisticsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 后台仪表盘服务
 */
@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private final UserMapper userMapper;
    private final SubdomainMapper subdomainMapper;
    private final DnsRecordMapper dnsRecordMapper;
    private final RootDomainMapper rootDomainMapper;
    private final TicketMapper ticketMapper;
    private final DnsLocationDashboardService dnsLocationDashboardService;
    private final UserRestrictionMapper userRestrictionMapper;
    private final MessageMapper messageMapper;
    private final ContentReviewTaskMapper contentReviewTaskMapper;
    private final ContentScanRecordMapper contentScanRecordMapper;
    private final AbuseReportMapper abuseReportMapper;
    private final DomainTransferMapper domainTransferMapper;
    private final LoginLogMapper loginLogMapper;
    private final UserMessageMapper userMessageMapper;
    
    @Cacheable(cacheNames = RedisCacheConfig.ADMIN_DASHBOARD_STATS_CACHE, key = "'default'", unless = "#result == null")
    public AdminDashboardStatsVO getStats() {
        AdminDashboardStatsVO stats = new AdminDashboardStatsVO();

        // User Stats
        stats.setTotalUsers(userMapper.selectCount(null));
        stats.setNormalUsers(userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getStatus, 0)));
        stats.setAbnormalUsers(userMapper.selectCount(new LambdaQueryWrapper<User>().in(User::getStatus, Arrays.asList(1, 2))));

        // Subdomain Stats
        stats.setTotalSubdomains(subdomainMapper.selectCount(null));
        stats.setNormalSubdomains(subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>().eq(Subdomain::getStatus, 1)));
        stats.setAbnormalSubdomains(subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>().in(Subdomain::getStatus, Arrays.asList(2, 3, 4))));

        // Other Stats
        stats.setTotalDnsRecords(dnsRecordMapper.selectCount(null));
        stats.setTotalRootDomains(rootDomainMapper.selectCount(null));
        
        // Pending Tickets (status = 0: 待处理)
        stats.setPendingTickets(ticketMapper.selectCount(new LambdaQueryWrapper<Ticket>().eq(Ticket::getStatus, 0)));
        
        // Pending Audits (subdomain status = 0: 审核中)
        stats.setPendingAudits(subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>().eq(Subdomain::getStatus, 0)));

        return stats;
    }

    @Cacheable(cacheNames = RedisCacheConfig.ADMIN_DASHBOARD_OVERVIEW_CACHE, key = "'default'", unless = "#result == null")
    public AdminDashboardOverviewVO getOverview() {
        AdminDashboardStatsVO stats = getStats();
        AdminDashboardOverviewVO overview = dnsLocationDashboardService.buildOverview(null, null);
        overview.setTotalUsers(stats.getTotalUsers());
        overview.setNormalUsers(stats.getNormalUsers());
        overview.setAbnormalUsers(stats.getAbnormalUsers());
        overview.setTotalSubdomains(stats.getTotalSubdomains());
        overview.setNormalSubdomains(stats.getNormalSubdomains());
        overview.setAbnormalSubdomains(stats.getAbnormalSubdomains());
        overview.setTotalDnsRecords(stats.getTotalDnsRecords());
        overview.setTotalRootDomains(stats.getTotalRootDomains());
        overview.setPendingTickets(stats.getPendingTickets());
        overview.setPendingAudits(stats.getPendingAudits());
        return overview;
    }

    public Long triggerGeoRefresh() {
        return dnsLocationDashboardService.triggerManualRefresh();
    }

    @Cacheable(cacheNames = RedisCacheConfig.ADMIN_DASHBOARD_STATISTICS_CACHE, key = "'default'", unless = "#result == null")
    public AdminStatisticsVO getStatistics() {
        AdminStatisticsVO statistics = new AdminStatisticsVO();
        AdminStatisticsVO.Overview overview = statistics.getOverview();

        overview.setTotalUsers(userMapper.selectCount(null));
        overview.setTwoFactorEnabledUsers(userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getTwoFactorEnabled, 1)));
        overview.setRestrictedUsers(userRestrictionMapper.selectCount(buildRestrictionQuery()));
        overview.setTotalSubdomains(subdomainMapper.selectCount(null));
        overview.setExpiringSoonSubdomains(subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>()
                .isNotNull(Subdomain::getExpireTime)
                .between(Subdomain::getExpireTime, LocalDateTime.now(), LocalDateTime.now().plusDays(30))));
        overview.setTotalDnsRecords(dnsRecordMapper.selectCount(null));
        overview.setEnabledDnsRecords(dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>().eq(DnsRecord::getStatus, 1)));
        overview.setTotalRootDomains(rootDomainMapper.selectCount(null));
        overview.setEnabledRootDomains(rootDomainMapper.selectCount(new LambdaQueryWrapper<RootDomain>().eq(RootDomain::getStatus, 0)));
        overview.setTotalTickets(ticketMapper.selectCount(null));
        overview.setUrgentTickets(ticketMapper.selectCount(new LambdaQueryWrapper<Ticket>().eq(Ticket::getPriority, 2)));
        overview.setTotalMessages(messageMapper.selectCount(null));
        overview.setPublishedMessages(messageMapper.selectCount(new LambdaQueryWrapper<Message>().isNotNull(Message::getPublishTime)));
        overview.setTotalContentReviewTasks(contentReviewTaskMapper.selectCount(null));
        overview.setPendingContentReviewTasks(contentReviewTaskMapper.selectCount(new LambdaQueryWrapper<ContentReviewTask>().in(ContentReviewTask::getTaskStatus, Arrays.asList(0, 1))));
        overview.setTotalContentScanRecords(contentScanRecordMapper.selectCount(null));
        overview.setUnhandledRiskScans(contentScanRecordMapper.selectCount(new LambdaQueryWrapper<ContentScanRecord>()
                .eq(ContentScanRecord::getHandled, 0)
                .in(ContentScanRecord::getScanResult, Arrays.asList(1, 2, 4))));
        overview.setTotalAbuseReports(abuseReportMapper.selectCount(null));
        overview.setTotalTransfers(domainTransferMapper.selectCount(null));
        overview.setActiveTransfers(domainTransferMapper.selectCount(new LambdaQueryWrapper<DomainTransfer>().eq(DomainTransfer::getStatus, 0)));
        overview.setTotalLoginLogs(loginLogMapper.selectCount(null));
        overview.setFailedLoginCount(loginLogMapper.selectCount(new LambdaQueryWrapper<LoginLog>().eq(LoginLog::getLoginResult, 1)));
        overview.setUnreadUserMessages(userMessageMapper.selectCount(new LambdaQueryWrapper<UserMessage>().eq(UserMessage::getIsRead, 0)));

        statistics.setUserStatusDistribution(buildDistribution(userMapper, "status", userStatusNameMap()));
        statistics.setUserRestrictionDistribution(buildRestrictionDistribution());
        statistics.setSubdomainStatusDistribution(buildDistribution(subdomainMapper, "status", subdomainStatusNameMap()));
        statistics.setRootDomainProviderDistribution(buildDistribution(rootDomainMapper, "dns_provider", rootDomainProviderNameMap()));
        statistics.setRootDomainTypeDistribution(buildDistribution(rootDomainMapper, "type", rootDomainTypeNameMap()));
        statistics.setDnsRecordTypeDistribution(buildDistribution(dnsRecordMapper, "record_type", null));
        statistics.setDnsRecordSyncDistribution(buildDistribution(dnsRecordMapper, "sync_status", dnsRecordSyncNameMap()));
        statistics.setTicketStatusDistribution(buildDistribution(ticketMapper, "status", ticketStatusNameMap()));
        statistics.setTicketPriorityDistribution(buildDistribution(ticketMapper, "priority", ticketPriorityNameMap()));
        statistics.setMessageTypeDistribution(buildDistribution(messageMapper, "type", null));
        statistics.setContentReviewTaskStatusDistribution(buildDistribution(contentReviewTaskMapper, "task_status", contentReviewTaskStatusNameMap()));
        statistics.setContentScanResultDistribution(buildDistribution(contentScanRecordMapper, "scan_result", contentScanResultNameMap()));
        statistics.setDomainTransferStatusDistribution(buildDistribution(domainTransferMapper, "status", domainTransferStatusNameMap()));
        statistics.setLoginResultDistribution(buildDistribution(loginLogMapper, "login_result", loginResultNameMap()));
        statistics.setUserRegistrationTrend(buildDateTrend(userMapper, "register_time", 14));
        statistics.setSubdomainCreationTrend(buildDateTrend(subdomainMapper, "created_at", 14));
        statistics.setTicketCreationTrend(buildDateTrend(ticketMapper, "created_at", 14));
        statistics.setContentScanTrend(buildDateTrend(contentScanRecordMapper, "scan_time", 14));

        return statistics;
    }

    private LambdaQueryWrapper<UserRestriction> buildRestrictionQuery() {
        return new LambdaQueryWrapper<UserRestriction>()
                .eq(UserRestriction::getRestrictRegisterDomain, 1)
                .or()
                .eq(UserRestriction::getRestrictTransferDomain, 1)
                .or()
                .eq(UserRestriction::getRestrictSubmitTicket, 1)
                .or()
                .eq(UserRestriction::getRestrictModifyDns, 1)
                .or()
                .eq(UserRestriction::getRestrictAddDeleteDns, 1)
                .or()
                .eq(UserRestriction::getRestrictModifyProfile, 1);
    }

    private List<AdminStatisticsVO.NameValueItem> buildRestrictionDistribution() {
        List<AdminStatisticsVO.NameValueItem> items = new ArrayList<>();
        items.add(new AdminStatisticsVO.NameValueItem("禁止注册域名", userRestrictionMapper.selectCount(new LambdaQueryWrapper<UserRestriction>().eq(UserRestriction::getRestrictRegisterDomain, 1))));
        items.add(new AdminStatisticsVO.NameValueItem("禁止转移域名", userRestrictionMapper.selectCount(new LambdaQueryWrapper<UserRestriction>().eq(UserRestriction::getRestrictTransferDomain, 1))));
        items.add(new AdminStatisticsVO.NameValueItem("禁止提交工单", userRestrictionMapper.selectCount(new LambdaQueryWrapper<UserRestriction>().eq(UserRestriction::getRestrictSubmitTicket, 1))));
        items.add(new AdminStatisticsVO.NameValueItem("禁止修改DNS", userRestrictionMapper.selectCount(new LambdaQueryWrapper<UserRestriction>().eq(UserRestriction::getRestrictModifyDns, 1))));
        items.add(new AdminStatisticsVO.NameValueItem("禁止增删DNS", userRestrictionMapper.selectCount(new LambdaQueryWrapper<UserRestriction>().eq(UserRestriction::getRestrictAddDeleteDns, 1))));
        items.add(new AdminStatisticsVO.NameValueItem("禁止修改资料", userRestrictionMapper.selectCount(new LambdaQueryWrapper<UserRestriction>().eq(UserRestriction::getRestrictModifyProfile, 1))));
        return items;
    }

    private <T> List<AdminStatisticsVO.NameValueItem> buildDistribution(com.baomidou.mybatisplus.core.mapper.BaseMapper<T> mapper,
                                                                        String column,
                                                                        Map<String, String> nameMap) {
        QueryWrapper<T> wrapper = new QueryWrapper<>();
        wrapper.select(column + " AS name", "COUNT(*) AS value");
        wrapper.groupBy(column);
        wrapper.orderByDesc("value");
        List<Map<String, Object>> rows = mapper.selectMaps(wrapper);
        List<AdminStatisticsVO.NameValueItem> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String rawName = row.get("name") == null ? "未知" : String.valueOf(row.get("name"));
            String displayName = nameMap == null ? rawName : nameMap.getOrDefault(rawName, rawName);
            Long value = row.get("value") == null ? 0L : Long.parseLong(String.valueOf(row.get("value")));
            items.add(new AdminStatisticsVO.NameValueItem(displayName, value));
        }
        return items;
    }

    private <T> List<AdminStatisticsVO.TrendItem> buildDateTrend(com.baomidou.mybatisplus.core.mapper.BaseMapper<T> mapper,
                                                                 String column,
                                                                 int days) {
        QueryWrapper<T> wrapper = new QueryWrapper<>();
        wrapper.select("DATE(" + column + ") AS date", "COUNT(*) AS value");
        wrapper.ge(column, LocalDate.now().minusDays(days - 1));
        wrapper.groupBy("DATE(" + column + ")");
        wrapper.orderByAsc("DATE(" + column + ")");
        List<Map<String, Object>> rows = mapper.selectMaps(wrapper);

        Map<String, Long> valueMap = new LinkedHashMap<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");
        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            valueMap.put(date.format(formatter), 0L);
        }
        for (Map<String, Object> row : rows) {
            if (row.get("date") == null) {
                continue;
            }
            LocalDate date = LocalDate.parse(String.valueOf(row.get("date")));
            valueMap.put(date.format(formatter), Long.parseLong(String.valueOf(row.get("value"))));
        }

        List<AdminStatisticsVO.TrendItem> items = new ArrayList<>();
        for (Map.Entry<String, Long> entry : valueMap.entrySet()) {
            items.add(new AdminStatisticsVO.TrendItem(entry.getKey(), entry.getValue()));
        }
        return items;
    }

    private Map<String, String> userStatusNameMap() {
        return mapOf("0", "正常", "1", "冻结", "2", "封禁");
    }

    private Map<String, String> subdomainStatusNameMap() {
        return mapOf("0", "审核中", "1", "正常", "2", "禁止操作", "3", "冻结", "4", "封禁", "6", "已注销");
    }

    private Map<String, String> rootDomainProviderNameMap() {
        return mapOf("aliyun", "阿里云", "tencent", "腾讯云");
    }

    private Map<String, String> rootDomainTypeNameMap() {
        return mapOf("1", "公开", "2", "私有");
    }

    private Map<String, String> dnsRecordSyncNameMap() {
        return mapOf("0", "待同步", "1", "已同步", "2", "同步失败");
    }

    private Map<String, String> ticketStatusNameMap() {
        return mapOf("0", "待处理", "1", "处理中", "2", "待用户回复", "3", "已关闭");
    }

    private Map<String, String> ticketPriorityNameMap() {
        return mapOf("0", "普通", "1", "重要", "2", "紧急");
    }

    private Map<String, String> contentReviewTaskStatusNameMap() {
        return mapOf("0", "待扫描", "1", "扫描中", "2", "已完成", "3", "失败", "4", "关闭");
    }

    private Map<String, String> contentScanResultNameMap() {
        return mapOf("0", "通过", "1", "可疑", "2", "异常", "3", "抓取失败", "4", "违规命中");
    }

    private Map<String, String> domainTransferStatusNameMap() {
        return mapOf("0", "待接受", "1", "已转出", "2", "已拒绝", "3", "已撤销", "4", "超时拒绝");
    }

    private Map<String, String> loginResultNameMap() {
        return mapOf("0", "成功", "1", "失败");
    }

    private Map<String, String> mapOf(String... values) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i += 2) {
            map.put(values[i], values[i + 1]);
        }
        return map;
    }
}
