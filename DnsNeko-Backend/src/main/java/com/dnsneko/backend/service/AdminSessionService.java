package com.dnsneko.backend.service;

import cn.hutool.crypto.SecureUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.Date;

@Service
public class AdminSessionService {

    private static final String SESSION_KEY_PREFIX = "auth:session:admin:";
    private static final String ADMIN_VERSION_PREFIX = "auth:admin:token-version:";

    private final StringRedisTemplate stringRedisTemplate;
    private final Duration sessionTimeout;
    private final Duration maxSessionDuration;

    public AdminSessionService(
            StringRedisTemplate stringRedisTemplate,
            @Value("${auth.admin-session-timeout-minutes:60}") long sessionTimeoutMinutes,
            @Value("${auth.admin-session-max-hours:48}") long maxSessionHours
    ) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.sessionTimeout = Duration.ofMinutes(sessionTimeoutMinutes);
        this.maxSessionDuration = Duration.ofHours(maxSessionHours);
    }

    public void createSession(String token, Long adminId) {
        stringRedisTemplate.opsForValue().set(buildSessionKey(token), String.valueOf(adminId), sessionTimeout);
    }

    public boolean isSessionActive(String token, Long adminId) {
        String value = stringRedisTemplate.opsForValue().get(buildSessionKey(token));
        return StringUtils.hasText(value) && String.valueOf(adminId).equals(value);
    }

    public void refreshSession(String token) {
        stringRedisTemplate.expire(buildSessionKey(token), sessionTimeout);
    }

    public void invalidateSession(String token) {
        stringRedisTemplate.delete(buildSessionKey(token));
    }

    public boolean isWithinMaxSessionDuration(Date issuedAt) {
        if (issuedAt == null) {
            return true;
        }
        return System.currentTimeMillis() - issuedAt.getTime() <= maxSessionDuration.toMillis();
    }

    public long currentTokenVersion(Long adminId) {
        String value = stringRedisTemplate.opsForValue().get(buildVersionKey(adminId));
        if (!StringUtils.hasText(value)) {
            return 0L;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    public long rotateTokenVersion(Long adminId) {
        Long version = stringRedisTemplate.opsForValue().increment(buildVersionKey(adminId));
        return version == null ? currentTokenVersion(adminId) : version;
    }

    private String buildSessionKey(String token) {
        return SESSION_KEY_PREFIX + SecureUtil.sha256(token);
    }

    private String buildVersionKey(Long adminId) {
        return ADMIN_VERSION_PREFIX + adminId;
    }
}
