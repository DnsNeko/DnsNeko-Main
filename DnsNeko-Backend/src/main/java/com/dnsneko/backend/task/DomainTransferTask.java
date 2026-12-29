package com.dnsneko.backend.task;

import com.dnsneko.backend.service.DomainTransferService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DomainTransferTask {

    private final DomainTransferService domainTransferService;

    @Scheduled(cron = "0 */10 * * * ?")
    public void processTimeoutTransfers() {
        log.info("[域名转移] 超时转移处理开始: action=process_timeout_transfers");
        try {
            DomainTransferService.TimeoutTransferProcessStats stats = domainTransferService.processTimeoutTransfers();
            log.info("[域名转移] 超时转移处理结束: action=process_timeout_transfers, status=success, candidateCount={}, timeoutCount={}",
                    stats.getCandidateCount(), stats.getTimeoutCount());
        } catch (Exception ex) {
            log.error("[域名转移] 超时转移处理结束: action=process_timeout_transfers, status=failed, reason={}", ex.getMessage(), ex);
            throw ex;
        }
    }
}
