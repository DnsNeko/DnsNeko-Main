package com.dnsneko.backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserLoginAsyncService {

    private final IpLocationService ipLocationService;
    private final LoginLogService loginLogService;
    private final NotificationService notificationService;

    @Async("notificationExecutor")
    public void handleLoginSuccess(Long userId, String username, String clientIp, String userAgent, String loginMethod, LocalDateTime loginTime) {
        try {
            String location = ipLocationService.resolveLocation(clientIp);
            loginLogService.recordLogin(userId, username, 0, 0, null, clientIp, userAgent, location);
            notificationService.notifyUserByTemplate(
                    userId,
                    "login_success",
                    Map.of(
                            "loginTime", loginTime,
                            "loginIp", clientIp,
                            "loginLocation", location,
                            "loginMethod", loginMethod
                    ),
                    "login_success"
            );
        } catch (Exception e) {
            log.error("Failed to process login success audit for user {}: {}", userId, e.getMessage(), e);
        }
    }
}
