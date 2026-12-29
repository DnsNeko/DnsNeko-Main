package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.constant.DomainStatusConstants;
import com.dnsneko.backend.entity.DnsRecord;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.DnsRecordMapper;
import com.dnsneko.backend.mapper.RootDomainMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class DomainLifecycleService {

    public static final String EXPIRED_OPERATION_MESSAGE = "该域名已到期，解析已暂停！将在%s天后彻底注销！要继续使用，请及时续期！";
    public static final String EXPIRED_FROZEN_OR_BANNED_MESSAGE = "该域名已到期，解析已暂停！冻结/封禁状态域名无法续期，到期后不会被系统自动释放！若有疑问请提交工单！";

    /**
     * 每次批处理最大过期域名条数，避免单次 cron tick 内大量调用上游堆积。
     * 超出部分交给下一次调度。
     */
    private static final int EXPIRED_PROCESS_BATCH_LIMIT = 500;

    private final SubdomainMapper subdomainMapper;
    private final DnsRecordMapper dnsRecordMapper;
    private final RootDomainMapper rootDomainMapper;
    private final SystemConfigService systemConfigService;
    private final NotificationService notificationService;
    private final DnsSyncService dnsSyncService;
    private final DomainAvailabilityCacheService domainAvailabilityCacheService;

    public static final class ExpiredDomainProcessStats {
        private final int candidateCount;
        private int renewReminderCount;
        private int expiredNoticeCount;
        private int recycledCount;
        private int failedCount;

        public ExpiredDomainProcessStats(int candidateCount) {
            this.candidateCount = candidateCount;
        }

        public int getCandidateCount() {
            return candidateCount;
        }

        public int getRenewReminderCount() {
            return renewReminderCount;
        }

        public int getExpiredNoticeCount() {
            return expiredNoticeCount;
        }

        public int getRecycledCount() {
            return recycledCount;
        }

        public int getFailedCount() {
            return failedCount;
        }

        public void incrementRenewReminderCount() {
            this.renewReminderCount++;
        }

        public void incrementExpiredNoticeCount() {
            this.expiredNoticeCount++;
        }

        public void incrementRecycledCount() {
            this.recycledCount++;
        }

        public void incrementFailedCount() {
            this.failedCount++;
        }
    }

    // 自注入代理，用于从公共方法调用其它 @Transactional 方法时走代理链。
    @Autowired
    @Lazy
    private DomainLifecycleService self;

    public int getExpireRetentionDays() {
        String value = systemConfigService.getConfigValue("expired_domain_retention_days");
        try {
            return value == null || value.isBlank() ? 7 : Math.max(Integer.parseInt(value), 0);
        } catch (NumberFormatException e) {
            return 7;
        }
    }

    public long getRemainingDays(Subdomain subdomain) {
        if (subdomain.getExpireTime() == null) {
            return Long.MAX_VALUE;
        }
        return ChronoUnit.DAYS.between(LocalDateTime.now(), subdomain.getExpireTime());
    }

    public boolean isExpired(Subdomain subdomain) {
        return subdomain.getExpireTime() != null && !subdomain.getExpireTime().isAfter(LocalDateTime.now());
    }

    public boolean isNearExpiry(Subdomain subdomain) {
        long remainingDays = getRemainingDays(subdomain);
        return remainingDays > 0 && Arrays.asList(1L, 3L, 7L).contains(remainingDays);
    }

    public String buildExpiredOperationNotice(Subdomain subdomain) {
        if (subdomain.getStatus() == DomainStatusConstants.FROZEN || subdomain.getStatus() == DomainStatusConstants.BANNED) {
            return EXPIRED_FROZEN_OR_BANNED_MESSAGE;
        }
        long overdueDays = Math.max(0, -getRemainingDays(subdomain));
        long left = Math.max(0, getExpireRetentionDays() - overdueDays);
        return String.format(EXPIRED_OPERATION_MESSAGE, left);
    }

    public void assertDnsOperable(Subdomain subdomain) {
        if (isExpired(subdomain)) {
            throw new BusinessException(403, buildExpiredOperationNotice(subdomain));
        }
    }

    /**
     * 批处理过期域名。移除外层 @Transactional，逐个子域独立处理：
     * - 单条异常不影响其它子域
     * - 上游 API 调用在小事务外部，避免长事务持有 DB 连接
     * - 仅本地数据写入缩在 @Transactional 小方法内使用代理调用
     */
    public ExpiredDomainProcessStats processExpiredDomains() {
        List<Subdomain> domains = subdomainMapper.selectList(new LambdaQueryWrapper<Subdomain>()
                .isNotNull(Subdomain::getExpireTime)
                .in(Subdomain::getStatus,
                        DomainStatusConstants.NORMAL,
                        DomainStatusConstants.FORBIDDEN,
                        DomainStatusConstants.FROZEN,
                        DomainStatusConstants.BANNED)
                .orderByAsc(Subdomain::getId)
                .last("LIMIT " + EXPIRED_PROCESS_BATCH_LIMIT));

        ExpiredDomainProcessStats stats = new ExpiredDomainProcessStats(domains.size());
        int retentionDays = getExpireRetentionDays();
        LocalDateTime now = LocalDateTime.now();
        for (Subdomain subdomain : domains) {
            try {
                processSingleExpiredCandidate(subdomain, retentionDays, now, stats);
            } catch (Exception e) {
                stats.incrementFailedCount();
                log.error("处理过期子域失败 subdomainId={} fullDomain={}: {}",
                        subdomain.getId(), subdomain.getFullDomain(), e.getMessage(), e);
            }
        }
        return stats;
    }

    private void processSingleExpiredCandidate(Subdomain subdomain, int retentionDays, LocalDateTime now,
                                               ExpiredDomainProcessStats stats) {
        if (subdomain.getExpireTime() == null) {
            return;
        }
        long remainingDays = ChronoUnit.DAYS.between(now, subdomain.getExpireTime());
        if (remainingDays > 0) {
            self.sendRenewRemindersIfNeeded(subdomain, remainingDays);
            stats.incrementRenewReminderCount();
            return;
        }
        markExpired(subdomain);
        stats.incrementExpiredNoticeCount();
        if (Math.abs(remainingDays) > retentionDays
                && subdomain.getStatus() != DomainStatusConstants.FROZEN
                && subdomain.getStatus() != DomainStatusConstants.BANNED) {
            cleanupAndDelete(subdomain);
            stats.incrementRecycledCount();
        }
    }

    /**
     * 标记子域为已到期：上游暂停解析在小事务外执行，用户通知单独事务。
     */
    public void markExpired(Subdomain subdomain) {
        if (subdomain.getStatus() == DomainStatusConstants.NORMAL || subdomain.getStatus() == DomainStatusConstants.FORBIDDEN) {
            // 上游调用（内部已有 per-subdomain 锁），不带事务
            try {
                dnsSyncService.suspendSubdomainResolution(subdomain.getId());
            } catch (Exception e) {
                log.error("暂停上游解析失败 subdomainId={}: {}", subdomain.getId(), e.getMessage(), e);
                // 不阻断后续用户提醒，上游暂停下次 cron 会重试
            }
        }
        self.sendExpiredNotice(subdomain);
    }

    @Transactional(rollbackFor = Exception.class)
    public void sendExpiredNotice(Subdomain subdomain) {
        notificationService.notifyUserByTemplateOncePerDay(
                subdomain.getUserId(),
                "domain_expired_reminder",
                Map.of(
                        "domain", subdomain.getFullDomain(),
                        "notice", buildExpiredOperationNotice(subdomain)
                ),
                "domain_expired_reminder",
                buildReminderTag(subdomain, "expired")
        );
    }

    /**
     * 回收到期域名：上游先调用暂停，再在小事务内清理本地数据。
     */
    public void cleanupAndDelete(Subdomain subdomain) {
        try {
            dnsSyncService.suspendSubdomainResolution(subdomain.getId());
        } catch (Exception e) {
            log.error("回收时暂停上游解析失败 subdomainId={}: {}", subdomain.getId(), e.getMessage(), e);
            // 本地删除仍可继续；上游便成孤儿记录，交给对账任务
        }
        self.deleteLocalSubdomainData(subdomain);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteLocalSubdomainData(Subdomain subdomain) {
        notificationService.notifyUserByTemplateOncePerDay(
                subdomain.getUserId(),
                "domain_cancellation_reminder",
                Map.of("domain", subdomain.getFullDomain()),
                "domain_cancellation_reminder",
                buildReminderTag(subdomain, "cancellation")
        );
        // 一次 SQL 批量删除所有解析记录，避免逐条发 N 次语句
        dnsRecordMapper.delete(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, subdomain.getId()));
        subdomainMapper.deleteById(subdomain.getId());
        domainAvailabilityCacheService.clearAll();
    }

    @Transactional(rollbackFor = Exception.class)
    public void sendRenewRemindersIfNeeded(Subdomain subdomain, long remainingDays) {
        RootDomain rootDomain = rootDomainMapper.selectById(subdomain.getRootDomainId());
        int renewDays = rootDomain != null && rootDomain.getRenewDays() != null ? rootDomain.getRenewDays() : 30;
        if (remainingDays <= renewDays) {
            notificationService.notifyUserByTemplateOncePerDay(
                    subdomain.getUserId(),
                    "domain_renewable_reminder",
                    Map.of(
                            "domain", subdomain.getFullDomain(),
                            "remainingDays", remainingDays
                    ),
                    "domain_renewable_reminder",
                    buildReminderTag(subdomain, "renewable-" + renewDays)
            );
        }
        if (isNearExpiry(subdomain)) {
            notificationService.notifyUserByTemplateOncePerDay(
                    subdomain.getUserId(),
                    "domain_will_expire_reminder",
                    Map.of(
                            "domain", subdomain.getFullDomain(),
                            "remainingDays", remainingDays
                    ),
                    "domain_will_expire_reminder",
                    buildReminderTag(subdomain, "will-expire-" + remainingDays)
            );
        }
    }

    private String buildReminderTag(Subdomain subdomain, String stage) {
        return "domain-reminder:" + subdomain.getId() + ":" + stage;
    }
}
