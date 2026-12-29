package com.dnsneko.backend.service;

import cn.hutool.crypto.SecureUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.Date;

/**
 * 用户登录会话服务
 */
@Service
public class UserSessionService {

    private static final String SESSION_KEY_PREFIX = "auth:session:user:";

    private final StringRedisTemplate stringRedisTemplate;
    private final Duration sessionTimeout;
    private final Duration maxSessionDuration;

    public UserSessionService(
            StringRedisTemplate stringRedisTemplate,
            @Value("${auth.user-session-timeout-minutes:60}") long sessionTimeoutMinutes,
            @Value("${auth.user-session-max-hours:48}") long maxSessionHours
    ) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.sessionTimeout = Duration.ofMinutes(sessionTimeoutMinutes);
        this.maxSessionDuration = Duration.ofHours(maxSessionHours);
    }

    public void createSession(String token, Long userId) {
        stringRedisTemplate.opsForValue().set(buildSessionKey(token), String.valueOf(userId), sessionTimeout);
    }

    public boolean isSessionActive(String token, Long userId) {
        String value = stringRedisTemplate.opsForValue().get(buildSessionKey(token));
        return StringUtils.hasText(value) && String.valueOf(userId).equals(value);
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

    private String buildSessionKey(String token) {
        return SESSION_KEY_PREFIX + SecureUtil.sha256(token);
    }
}
