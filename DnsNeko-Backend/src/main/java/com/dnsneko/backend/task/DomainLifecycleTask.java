package com.dnsneko.backend.task;

import com.dnsneko.backend.service.DomainLifecycleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DomainLifecycleTask {

    private final DomainLifecycleService domainLifecycleService;

    @Scheduled(cron = "0 */5 * * * ?")
    public void syncExpiredDomains() {
        log.info("[域名生命周期] 过期域名处理开始: action=process_expired_domains");
        try {
            DomainLifecycleService.ExpiredDomainProcessStats stats = domainLifecycleService.processExpiredDomains();
            log.info("[域名生命周期] 过期域名处理结束: action=process_expired_domains, status=success, candidateCount={}, renewReminderCount={}, expiredNoticeCount={}, recycledCount={}, failedCount={}",
                    stats.getCandidateCount(),
                    stats.getRenewReminderCount(),
                    stats.getExpiredNoticeCount(),
                    stats.getRecycledCount(),
                    stats.getFailedCount());
        } catch (Exception ex) {
            log.error("[域名生命周期] 过期域名处理结束: action=process_expired_domains, status=failed, reason={}", ex.getMessage(), ex);
            throw ex;
        }
    }
}
