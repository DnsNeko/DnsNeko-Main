package com.dnsneko.backend.task;

import com.dnsneko.backend.service.EAliasUpdateTaskService;
import com.dnsneko.backend.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EAliasUpdateTaskRunner {

    private final EAliasUpdateTaskService eAliasUpdateTaskService;
    private final SystemConfigService systemConfigService;

    @Scheduled(cron = "0 */5 * * * ?")
    public void refreshEAliasRecords() {
        int intervalMinutes = systemConfigService.getIntConfigValue("e_alias_update_interval_minutes", 5);
        if (intervalMinutes <= 0) {
            log.debug("[E-ALIAS] refresh disabled by config e_alias_update_interval_minutes={}", intervalMinutes);
            return;
        }
        log.info("[E-ALIAS] scheduled refresh started, intervalMinutes={}", intervalMinutes);
        try {
            eAliasUpdateTaskService.refreshAllActiveTasks();
        } catch (Exception e) {
            log.error("[E-ALIAS] scheduled refresh failed: {}", e.getMessage(), e);
            throw e;
        }
    }
}
