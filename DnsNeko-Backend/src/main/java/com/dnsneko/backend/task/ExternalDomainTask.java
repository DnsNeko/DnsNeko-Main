package com.dnsneko.backend.task;

import com.dnsneko.backend.constant.ExternalDomainNsStatusConstants;
import com.dnsneko.backend.entity.ExternalDomain;
import com.dnsneko.backend.mapper.ExternalDomainMapper;
import com.dnsneko.backend.service.ExternalDomainNsService;
import com.dnsneko.backend.service.ExternalDomainService;
import com.dnsneko.backend.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExternalDomainTask {

    private final ExternalDomainMapper externalDomainMapper;
    private final ExternalDomainNsService externalDomainNsService;
    private final ExternalDomainService externalDomainService;
    private final NotificationService notificationService;

    public static final class ExternalDomainProcessStats {
        private final int totalCount;
        private int successCount;
        private int failedCount;
        private int nsActivatedCount;
        private int nsDeactivatedCount;
        private int remind12hCount;
        private int deletedTimeoutCount;
        private int remindAbnormalCount;
        private int deletedNsTimeoutCount;

        public ExternalDomainProcessStats(int totalCount) {
            this.totalCount = totalCount;
        }

        public int getTotalCount() {
            return totalCount;
        }

        public int getSuccessCount() {
            return successCount;
        }

        public int getFailedCount() {
            return failedCount;
        }

        public int getNsActivatedCount() {
            return nsActivatedCount;
        }

        public int getNsDeactivatedCount() {
            return nsDeactivatedCount;
        }

        public int getRemind12hCount() {
            return remind12hCount;
        }

        public int getDeletedTimeoutCount() {
            return deletedTimeoutCount;
        }

        public int getRemindAbnormalCount() {
            return remindAbnormalCount;
        }

        public int getDeletedNsTimeoutCount() {
            return deletedNsTimeoutCount;
        }

        void incrementSuccessCount() {
            successCount++;
        }

        void incrementFailedCount() {
            failedCount++;
        }

        void incrementNsActivatedCount() {
            nsActivatedCount++;
        }

        void incrementNsDeactivatedCount() {
            nsDeactivatedCount++;
        }

        void incrementRemind12hCount() {
            remind12hCount++;
        }

        void incrementDeletedTimeoutCount() {
            deletedTimeoutCount++;
        }

        void incrementRemindAbnormalCount() {
            remindAbnormalCount++;
        }

        void incrementDeletedNsTimeoutCount() {
            deletedNsTimeoutCount++;
        }
    }

    @Scheduled(cron = "0 */30 * * * ?")
    public void processExternalDomains() {
        log.info("[外部域名] NS刷新定时任务开始: action=process_external_domains");
        try {
            List<ExternalDomain> domains = externalDomainMapper.selectList(null);
            ExternalDomainProcessStats stats = new ExternalDomainProcessStats(domains.size());
            for (ExternalDomain domain : domains) {
                try {
                    processDomain(domain, stats);
                    stats.incrementSuccessCount();
                } catch (Exception e) {
                    stats.incrementFailedCount();
                    log.error("[外部域名] 单域名处理失败: domain={}, reason={}", domain.getDomain(), e.getMessage(), e);
                }
            }
            log.info("[外部域名] NS刷新定时任务结束: action=process_external_domains, status=success, totalCount={}, successCount={}, failedCount={}, nsActivatedCount={}, nsDeactivatedCount={}, remind12hCount={}, deletedTimeoutCount={}, remindAbnormalCount={}, deletedNsTimeoutCount={}",
                    stats.getTotalCount(),
                    stats.getSuccessCount(),
                    stats.getFailedCount(),
                    stats.getNsActivatedCount(),
                    stats.getNsDeactivatedCount(),
                    stats.getRemind12hCount(),
                    stats.getDeletedTimeoutCount(),
                    stats.getRemindAbnormalCount(),
                    stats.getDeletedNsTimeoutCount());
        } catch (Exception ex) {
            log.error("[外部域名] NS刷新定时任务结束: action=process_external_domains, status=failed, reason={}", ex.getMessage(), ex);
            throw ex;
        }
    }

    private void processDomain(ExternalDomain domain, ExternalDomainProcessStats stats) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime created = domain.getCreatedAt();
        boolean everValid = domain.getNsEverValid() != null && domain.getNsEverValid() == 1;

        int previousNs = domain.getNsStatus() != null ? domain.getNsStatus() : ExternalDomainNsStatusConstants.ABNORMAL;
        externalDomainNsService.refreshNsStatus(domain);
        domain = externalDomainMapper.selectById(domain.getId());
        int newNs = domain.getNsStatus() != null ? domain.getNsStatus() : ExternalDomainNsStatusConstants.ABNORMAL;
        if (previousNs != ExternalDomainNsStatusConstants.NORMAL && newNs == ExternalDomainNsStatusConstants.NORMAL) {
            stats.incrementNsActivatedCount();
        } else if (previousNs == ExternalDomainNsStatusConstants.NORMAL && newNs != ExternalDomainNsStatusConstants.NORMAL) {
            stats.incrementNsDeactivatedCount();
        }

        if (!everValid && domain.getNsEverValid() != null && domain.getNsEverValid() == 0) {
            if (created != null && created.plusHours(12).isBefore(now)
                    && (domain.getRemind12hSent() == null || domain.getRemind12hSent() != 1)) {
                notify(domain, "external_domain_ns_pending_12h");
                domain.setRemind12hSent(1);
                externalDomainMapper.updateById(domain);
                stats.incrementRemind12hCount();
            }
            if (created != null && created.plusHours(72).isBefore(now)) {
                notify(domain, "external_domain_deleted_timeout");
                externalDomainService.deleteDomainByAdmin(domain.getId());
                stats.incrementDeletedTimeoutCount();
                return;
            }
        }

        if (domain.getNsStatus() != null && domain.getNsStatus() == ExternalDomainNsStatusConstants.ABNORMAL
                && everValid) {
            LocalDateTime lastRemind = domain.getNsLastRemindAt();
            if (lastRemind == null || lastRemind.plusHours(24).isBefore(now)) {
                notifyNsAbnormal(domain);
                domain.setNsLastRemindAt(now);
                externalDomainMapper.updateById(domain);
                stats.incrementRemindAbnormalCount();
            }
            if (lastRemind != null && lastRemind.plusDays(7).isBefore(now)) {
                notify(domain, "external_domain_deleted_ns_timeout");
                externalDomainService.deleteDomainByAdmin(domain.getId());
                stats.incrementDeletedNsTimeoutCount();
            }
        }
    }

    private void notify(ExternalDomain domain, String templateKey) {
        notificationService.notifyUserByTemplate(
                domain.getUserId(),
                templateKey,
                Map.of("domain", domain.getDomain()),
                templateKey
        );
    }

    private void notifyNsAbnormal(ExternalDomain domain) {
        String parentWarning = externalDomainNsService.buildParentDelegationWarning(domain);
        notificationService.notifyUserByTemplate(
                domain.getUserId(),
                "external_domain_ns_abnormal",
                Map.of("domain", domain.getDomain(), "parentWarning", parentWarning),
                "external_domain_ns_abnormal"
        );
    }
}
