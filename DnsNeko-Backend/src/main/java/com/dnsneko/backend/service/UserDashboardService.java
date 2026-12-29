package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.entity.DnsProviderAccount;
import com.dnsneko.backend.entity.DnsRecord;
import com.dnsneko.backend.entity.ExternalDomain;
import com.dnsneko.backend.entity.ExternalDnsRecord;
import com.dnsneko.backend.entity.Message;
import com.dnsneko.backend.entity.DomainTransfer;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.entity.Ticket;
import com.dnsneko.backend.entity.UserMessage;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.DnsProviderAccountMapper;
import com.dnsneko.backend.mapper.DnsRecordMapper;
import com.dnsneko.backend.mapper.DomainTransferMapper;
import com.dnsneko.backend.mapper.ExternalDnsRecordMapper;
import com.dnsneko.backend.mapper.ExternalDomainMapper;
import com.dnsneko.backend.mapper.MessageMapper;
import com.dnsneko.backend.mapper.RootDomainMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.mapper.TicketMapper;
import com.dnsneko.backend.mapper.UserMessageMapper;
import com.dnsneko.backend.service.SystemConfigService;
import com.dnsneko.backend.vo.UserDashboardDnsAnalyticsDomainVO;
import com.dnsneko.backend.vo.UserDashboardDnsAnalyticsVO;
import com.dnsneko.backend.vo.UserDashboardVO;
import com.tencentcloudapi.common.exception.TencentCloudSDKException;
import com.tencentcloudapi.dnspod.v20210323.models.DescribeSubdomainAnalyticsResponse;
import com.tencentcloudapi.dnspod.v20210323.models.DomainAnalyticsDetail;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 用户仪表盘服务
 */
@Service
@RequiredArgsConstructor
public class UserDashboardService {

    private final SubdomainMapper subdomainMapper;
    private final ExternalDomainMapper externalDomainMapper;
    private final TicketMapper ticketMapper;
    private final MessageMapper messageMapper;
    private final UserMessageMapper userMessageMapper;
    private final DnsRecordMapper dnsRecordMapper;
    private final ExternalDnsRecordMapper externalDnsRecordMapper;
    private final DomainTransferMapper domainTransferMapper;
    private final RootDomainMapper rootDomainMapper;
    private final DnsProviderAccountMapper dnsProviderAccountMapper;
    private final TencentCloudDnsService tencentCloudDnsService;
    private final SystemConfigService systemConfigService;

    @Cacheable(cacheNames = RedisCacheConfig.USER_DASHBOARD_CACHE, key = "#userId", unless = "#result == null")
    public UserDashboardVO getDashboardStats(Long userId) {
        UserDashboardVO vo = new UserDashboardVO();
        
        // 1. 域名总数（站内 + 外部）
        LambdaQueryWrapper<Subdomain> domainQuery = new LambdaQueryWrapper<>();
        domainQuery.eq(Subdomain::getUserId, userId);
        Long internalDomainCount = subdomainMapper.selectCount(domainQuery);
        Long externalDomainCount = externalDomainMapper.selectCount(new LambdaQueryWrapper<ExternalDomain>()
                .eq(ExternalDomain::getUserId, userId));
        vo.setDomainCount(internalDomainCount + externalDomainCount);
        
        // 2. DNS记录总数（站内 + 外部）
        List<Long> subdomainIds = subdomainMapper.selectObjs(new LambdaQueryWrapper<Subdomain>()
                        .select(Subdomain::getId)
                        .eq(Subdomain::getUserId, userId))
                .stream()
                .filter(Objects::nonNull)
                .map(item -> (Long) item)
                .toList();
        Long internalDnsCount = subdomainIds.isEmpty()
                ? 0L
                : dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>()
                .in(DnsRecord::getSubdomainId, subdomainIds));

        List<Long> externalDomainIds = externalDomainMapper.selectObjs(new LambdaQueryWrapper<ExternalDomain>()
                        .select(ExternalDomain::getId)
                        .eq(ExternalDomain::getUserId, userId))
                .stream()
                .filter(Objects::nonNull)
                .map(item -> (Long) item)
                .toList();
        Long externalDnsCount = externalDomainIds.isEmpty()
                ? 0L
                : externalDnsRecordMapper.selectCount(new LambdaQueryWrapper<ExternalDnsRecord>()
                .in(ExternalDnsRecord::getExternalDomainId, externalDomainIds));
        vo.setDnsRecordCount(internalDnsCount + externalDnsCount);
        
        // 3. 待处理工单 (状态不是3-已关闭)
        LambdaQueryWrapper<Ticket> ticketQuery = new LambdaQueryWrapper<>();
        ticketQuery.eq(Ticket::getUserId, userId)
                   .ne(Ticket::getStatus, 3);
        vo.setPendingTicketCount(ticketMapper.selectCount(ticketQuery));

        LambdaQueryWrapper<Ticket> pendingReplyTicketQuery = new LambdaQueryWrapper<>();
        pendingReplyTicketQuery.eq(Ticket::getUserId, userId)
                .eq(Ticket::getStatus, 2);
        vo.setPendingReplyTicketCount(ticketMapper.selectCount(pendingReplyTicketQuery));

        LambdaQueryWrapper<DomainTransfer> pendingTransferInQuery = new LambdaQueryWrapper<>();
        pendingTransferInQuery.eq(DomainTransfer::getToUserId, userId)
                .eq(DomainTransfer::getStatus, 0);
        vo.setPendingTransferInCount(domainTransferMapper.selectCount(pendingTransferInQuery));
        
        // 3. 未读消息
        // 先查 user_message 中 is_read=0 的
        LambdaQueryWrapper<UserMessage> unreadQuery = new LambdaQueryWrapper<>();
        unreadQuery.eq(UserMessage::getUserId, userId)
                   .eq(UserMessage::getIsRead, 0);
        vo.setUnreadMessageCount(userMessageMapper.selectCount(unreadQuery));
        // 注意：这里没有算全体消息但还没插入user_message表的情况，
        // 简化起见，我们假设 AdminMessageService 在发全体消息时已经插入了 user_message
        // 或者用户查看列表时才同步。对于仪表盘数字，只统计 user_message 表即可。
        
        // 4. 最近消息 (取前5条)
        // 联表查询比较麻烦，这里简单处理：先查 user_message
        LambdaQueryWrapper<UserMessage> msgQuery = new LambdaQueryWrapper<>();
        msgQuery.eq(UserMessage::getUserId, userId)
                .orderByDesc(UserMessage::getId);
        Page<UserMessage> msgPage = userMessageMapper.selectPage(new Page<>(1, 5), msgQuery);
        List<Long> messageIds = msgPage.getRecords().stream()
                .map(UserMessage::getMessageId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, Message> messageMap = messageIds.isEmpty()
                ? Map.of()
                : messageMapper.selectBatchIds(messageIds).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Message::getId, Function.identity(), (left, right) -> left));
        
        List<UserDashboardVO.DashboardMessageVO> recentMessages = msgPage.getRecords().stream()
                .map(um -> {
                    Message msg = messageMap.get(um.getMessageId());
                    if (msg == null) {
                        return null;
                    }
                    UserDashboardVO.DashboardMessageVO mvo = new UserDashboardVO.DashboardMessageVO();
                    mvo.setId(msg.getId());
                    mvo.setTitle(msg.getTitle());
                    mvo.setType(msg.getType());
                    mvo.setTime(msg.getPublishTime());
                    mvo.setRead(um.getIsRead() == 1);
                    return mvo;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        vo.setRecentMessages(recentMessages);
        
        // 5. 公告 (类型为"公告"的前3条)
        LambdaQueryWrapper<Message> announceQuery = new LambdaQueryWrapper<>();
        announceQuery.eq(Message::getType, "公告")
                     .orderByDesc(Message::getPublishTime);
        Page<Message> announcePage = messageMapper.selectPage(new Page<>(1, 3), announceQuery);
        
        List<UserDashboardVO.DashboardMessageVO> announcements = announcePage.getRecords().stream().map(msg -> {
            UserDashboardVO.DashboardMessageVO mvo = new UserDashboardVO.DashboardMessageVO();
            mvo.setId(msg.getId());
            mvo.setTitle(msg.getTitle()); // 这里用 title 代替 content 简略显示，或者前端展示 content
            mvo.setType(msg.getType());
            mvo.setTime(msg.getPublishTime());
            mvo.setRead(true); // 公告默认已读或者不显示红点
            return mvo;
        }).collect(Collectors.toList());
        vo.setAnnouncements(announcements);
        
        // 6. 最近访问域名 (其实是最近注册的域名)
        LambdaQueryWrapper<Subdomain> recentDomainQuery = new LambdaQueryWrapper<>();
        recentDomainQuery.eq(Subdomain::getUserId, userId)
                         .orderByDesc(Subdomain::getRegisterTime);
        Page<Subdomain> domainPage = subdomainMapper.selectPage(new Page<>(1, 5), recentDomainQuery);
        
        List<UserDashboardVO.DashboardDomainVO> recentDomains = domainPage.getRecords().stream().map(d -> {
            UserDashboardVO.DashboardDomainVO dvo = new UserDashboardVO.DashboardDomainVO();
            dvo.setId(d.getId());
            dvo.setDomain(d.getFullDomain());
            dvo.setTime(d.getRegisterTime());
            dvo.setExpireTime(d.getExpireTime());
            RootDomain rootDomain = rootDomainMapper.selectById(d.getRootDomainId());
            dvo.setRegisterTier(rootDomain != null && rootDomain.getRegisterTier() != null ? rootDomain.getRegisterTier() : 0);
            return dvo;
        }).collect(Collectors.toList());
        vo.setRecentDomains(recentDomains);
        
        return vo;
    }

    public List<UserDashboardDnsAnalyticsDomainVO> getDnsAnalyticsDomains(Long userId) {
        if (!isDnsQueryStatsEnabled()) {
            throw new BusinessException(403, "DNS 查询统计已被管理员禁用");
        }
        List<Subdomain> subdomains = subdomainMapper.selectList(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getUserId, userId)
                .eq(Subdomain::getStatus, 1)
                .orderByDesc(Subdomain::getRegisterTime));
        if (subdomains.isEmpty()) {
            return List.of();
        }
        List<UserDashboardDnsAnalyticsDomainVO> result = new ArrayList<>();
        for (Subdomain subdomain : subdomains) {
            RootDomain rootDomain = rootDomainMapper.selectById(subdomain.getRootDomainId());
            UserDashboardDnsAnalyticsDomainVO vo = new UserDashboardDnsAnalyticsDomainVO();
            vo.setId(subdomain.getId());
            vo.setDomain(subdomain.getFullDomain());
            vo.setSupported(isTencentCloudProOrAbove(rootDomain));
            result.add(vo);
        }
        return result;
    }

    @Cacheable(cacheNames = RedisCacheConfig.USER_DASHBOARD_DNS_ANALYTICS_CACHE, key = "#userId + ':' + #subdomainId + ':' + #days", unless = "#result == null")
    public UserDashboardDnsAnalyticsVO getDnsAnalytics(Long userId, Long subdomainId, Integer days) {
        if (!isDnsQueryStatsEnabled()) {
            throw new BusinessException(403, "DNS 查询统计已被管理员禁用");
        }
        Subdomain subdomain = subdomainMapper.selectOne(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getId, subdomainId)
                .eq(Subdomain::getUserId, userId)
                .eq(Subdomain::getStatus, 1)
                .last("limit 1"));
        if (subdomain == null) {
            throw new BusinessException(400, "域名不存在或状态不正常");
        }
        RootDomain rootDomain = rootDomainMapper.selectById(subdomain.getRootDomainId());
        if (!isTencentCloudProOrAbove(rootDomain)) {
            throw new BusinessException(400, "当前域名不支持 DNS 查询统计");
        }
        DnsProviderAccount account = dnsProviderAccountMapper.selectById(rootDomain.getAccountId());
        if (account == null || account.getStatus() == null || account.getStatus() != 0) {
            throw new BusinessException(400, "DNS 服务商账号不可用");
        }
        int rangeDays = normalizeAnalyticsDays(days);
        boolean hourly = rangeDays == 1;
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = hourly ? endDate.minusDays(1L) : endDate.minusDays(rangeDays - 1L);
        try {
            DescribeSubdomainAnalyticsResponse response = tencentCloudDnsService.describeSubdomainAnalytics(
                    account.getAccessKey(),
                    account.getSecretKey(),
                    rootDomain.getDomain(),
                    subdomain.getSubdomain(),
                    startDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    endDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    hourly ? "HOUR" : "DATE"
            );
            return hourly
                    ? buildHourlyDnsAnalyticsVO(subdomain, response)
                    : buildDnsAnalyticsVO(subdomain, startDate, endDate, response);
        } catch (TencentCloudSDKException e) {
            throw new BusinessException(500, "获取 DNS 查询统计失败：" + e.getMessage());
        }
    }

    private int normalizeAnalyticsDays(Integer days) {
        if (days == null) {
            return 7;
        }
        if (days == 1 || days == 7 || days == 30) {
            return days;
        }
        return 7;
    }

    private boolean isTencentCloudProOrAbove(RootDomain rootDomain) {
        if (rootDomain == null || rootDomain.getAccountId() == null) {
            return false;
        }
        DnsProviderAccount account = dnsProviderAccountMapper.selectById(rootDomain.getAccountId());
        if (account == null || !"tencentcloud".equalsIgnoreCase(account.getProvider())) {
            return false;
        }
        String grade = rootDomain.getProviderPlanCode() == null ? "" : rootDomain.getProviderPlanCode().toUpperCase();
        return grade.contains("PRO") || grade.contains("PLUS") || grade.contains("ULTRA") || grade.contains("ENTERPRISE");
    }

    private UserDashboardDnsAnalyticsVO buildDnsAnalyticsVO(Subdomain subdomain, LocalDate startDate, LocalDate endDate, DescribeSubdomainAnalyticsResponse response) {
        Map<String, Long> valueMap = new HashMap<>();
        if (response != null && response.getData() != null) {
            for (DomainAnalyticsDetail detail : response.getData()) {
                if (detail != null && detail.getDateKey() != null) {
                    valueMap.put(normalizeDateKey(detail.getDateKey()), detail.getNum() == null ? 0L : detail.getNum());
                }
            }
        }
        List<UserDashboardDnsAnalyticsVO.PointVO> points = new ArrayList<>();
        Long total = 0L;
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            String key = date.format(DateTimeFormatter.ISO_LOCAL_DATE);
            Long value = valueMap.getOrDefault(key, 0L);
            UserDashboardDnsAnalyticsVO.PointVO point = new UserDashboardDnsAnalyticsVO.PointVO();
            point.setDate(key);
            point.setValue(value);
            points.add(point);
            total += value;
        }
        points.sort(Comparator.comparing(UserDashboardDnsAnalyticsVO.PointVO::getDate));
        UserDashboardDnsAnalyticsVO vo = new UserDashboardDnsAnalyticsVO();
        vo.setSubdomainId(subdomain.getId());
        vo.setDomain(subdomain.getFullDomain());
        vo.setStartDate(startDate.format(DateTimeFormatter.ISO_LOCAL_DATE));
        vo.setEndDate(endDate.format(DateTimeFormatter.ISO_LOCAL_DATE));
        vo.setTotal(total);
        vo.setPoints(points);
        return vo;
    }

    private UserDashboardDnsAnalyticsVO buildHourlyDnsAnalyticsVO(Subdomain subdomain, DescribeSubdomainAnalyticsResponse response) {
        LocalDateTime endHour = LocalDateTime.now().truncatedTo(ChronoUnit.HOURS);
        LocalDateTime startHour = endHour.minusHours(23L);
        Map<String, Long> valueMap = new HashMap<>();
        if (response != null && response.getData() != null) {
            for (DomainAnalyticsDetail detail : response.getData()) {
                if (detail != null && detail.getDateKey() != null) {
                    valueMap.put(normalizeHourKey(detail.getDateKey()), detail.getNum() == null ? 0L : detail.getNum());
                }
            }
        }
        List<UserDashboardDnsAnalyticsVO.PointVO> points = new ArrayList<>();
        Long total = 0L;
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:00");
        for (LocalDateTime hour = startHour; !hour.isAfter(endHour); hour = hour.plusHours(1L)) {
            String key = hour.format(formatter);
            Long value = valueMap.getOrDefault(key, 0L);
            UserDashboardDnsAnalyticsVO.PointVO point = new UserDashboardDnsAnalyticsVO.PointVO();
            point.setDate(key);
            point.setValue(value);
            points.add(point);
            total += value;
        }
        UserDashboardDnsAnalyticsVO vo = new UserDashboardDnsAnalyticsVO();
        vo.setSubdomainId(subdomain.getId());
        vo.setDomain(subdomain.getFullDomain());
        vo.setStartDate(startHour.format(formatter));
        vo.setEndDate(endHour.format(formatter));
        vo.setTotal(total);
        vo.setPoints(points);
        return vo;
    }

    private String normalizeDateKey(String dateKey) {
        if (dateKey.length() == 8) {
            return dateKey.substring(0, 4) + "-" + dateKey.substring(4, 6) + "-" + dateKey.substring(6, 8);
        }
        return dateKey;
    }

    private boolean isDnsQueryStatsEnabled() {
        return "true".equalsIgnoreCase(systemConfigService.getConfigValue("frontend_dns_query_stats_enabled"));
    }

    private String normalizeHourKey(String dateKey) {
        if (dateKey.length() == 10) {
            return dateKey.substring(0, 4) + "-" + dateKey.substring(4, 6) + "-" + dateKey.substring(6, 8) + " " + dateKey.substring(8, 10) + ":00";
        }
        if (dateKey.length() == 13) {
            return dateKey.substring(0, 13) + ":00";
        }
        return dateKey;
    }
}
