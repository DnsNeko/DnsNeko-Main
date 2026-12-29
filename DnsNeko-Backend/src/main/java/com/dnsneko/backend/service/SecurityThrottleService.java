package com.dnsneko.backend.service;

import com.dnsneko.backend.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class SecurityThrottleService {

    private static final String ACCOUNT_RATE_LIMIT_PREFIX = "security:rate-limit:account:";
    private static final String RESOURCE_RATE_LIMIT_PREFIX = "security:rate-limit:resource:";
    private static final String COOLDOWN_PREFIX = "security:cooldown:";
    private static final String LOGIN_FAIL_COUNT_PREFIX = "security:login-fail:count:";
    private static final String LOGIN_LOCK_PREFIX = "security:login-lock:";
    private static final String LOGIN_IP_RATE_PREFIX = "security:login-ip:rate:";
    private static final String LOGIN_IP_LOCK_PREFIX = "security:login-ip:lock:";
    private static final String ERROR_LOGIN_LOCKED = "AUTH_LOGIN_LOCKED";
    private static final String ERROR_LOGIN_IP_RATE_LIMITED = "AUTH_LOGIN_IP_RATE_LIMITED";

    private final StringRedisTemplate stringRedisTemplate;

    @Value("${security.login-lock.max-failures:5}")
    private int loginLockMaxFailures;

    @Value("${security.login-lock.lock-minutes:15}")
    private long loginLockMinutes;

    @Value("${security.login-lock.fail-window-minutes:15}")
    private long loginFailWindowMinutes;

    @Value("${security.login-ip-rate-limit.max-requests:5}")
    private int loginIpRateLimitMaxRequests;

    @Value("${security.login-ip-rate-limit.window-seconds:60}")
    private long loginIpRateLimitWindowSeconds;

    @Value("${security.login-ip-rate-limit.lock-seconds:60}")
    private long loginIpRateLimitLockSeconds;

    public void ensureCooldownAllowed(String resourceKey, int cooldownSeconds, String messagePrefix) {
        String redisKey = COOLDOWN_PREFIX + resourceKey;
        Boolean acquired = stringRedisTemplate.opsForValue().setIfAbsent(redisKey, "1", Duration.ofSeconds(cooldownSeconds));
        if (Boolean.FALSE.equals(acquired)) {
            int remaining = Math.max(1, getCooldownRemainingSeconds(resourceKey));
            throw BusinessException.of(429, "RATE_LIMITED", remaining);
        }
    }

    public int getCooldownRemainingSeconds(String resourceKey) {
        String redisKey = COOLDOWN_PREFIX + resourceKey;
        Long ttl = stringRedisTemplate.getExpire(redisKey, TimeUnit.SECONDS);
        return ttl != null && ttl > 0 ? (int) Math.ceil(ttl.doubleValue()) : 0;
    }

    public void ensureAccountActionAllowed(Long userId, String actionKey, int limit, int windowSeconds, String errorCode, String message) {
        if (userId == null) {
            throw BusinessException.of(401, "AUTH_UNAUTHORIZED");
        }
        ensureResourceActionAllowed(ACCOUNT_RATE_LIMIT_PREFIX + actionKey + ":" + userId, limit, windowSeconds, errorCode, message);
    }

    public void ensureResourceActionAllowed(String resourceKey, int limit, int windowSeconds, String message) {
        ensureResourceActionAllowed(RESOURCE_RATE_LIMIT_PREFIX + resourceKey, limit, windowSeconds, message, message);
    }

    private void ensureResourceActionAllowed(String redisKey, int limit, int windowSeconds, String errorCode, String message) {
        Long current = stringRedisTemplate.opsForValue().increment(redisKey);
        if (current != null && current == 1L) {
            stringRedisTemplate.expire(redisKey, Duration.ofSeconds(windowSeconds));
        }
        if (current != null && current > limit) {
            throw BusinessException.of(429, errorCode);
        }
    }

    public void ensureLoginNotLocked(String account) {
        String normalizedAccount = normalizeAccount(account);
        if (!StringUtils.hasText(normalizedAccount)) {
            return;
        }
        String lockKey = LOGIN_LOCK_PREFIX + normalizedAccount;
        String lockedValue = stringRedisTemplate.opsForValue().get(lockKey);
        if (StringUtils.hasText(lockedValue)) {
            Long ttlSeconds = stringRedisTemplate.getExpire(lockKey, TimeUnit.SECONDS);
            if (ttlSeconds != null && ttlSeconds > 0) {
                throw BusinessException.ofKey(429, ERROR_LOGIN_LOCKED, "auth.login_locked_minutes", Math.max(1, (ttlSeconds + 59) / 60));
            }
            throw BusinessException.ofKey(429, ERROR_LOGIN_LOCKED, "auth.login_locked_later");
        }
    }

    public void ensureLoginIpAllowed(String clientIp) {
        String normalizedIp = normalizeClientIp(clientIp);
        if (!StringUtils.hasText(normalizedIp)) {
            return;
        }
        String lockKey = LOGIN_IP_LOCK_PREFIX + normalizedIp;
        String lockedValue = stringRedisTemplate.opsForValue().get(lockKey);
        if (StringUtils.hasText(lockedValue)) {
            Long ttlSeconds = stringRedisTemplate.getExpire(lockKey, TimeUnit.SECONDS);
            if (ttlSeconds != null && ttlSeconds > 0) {
                throw BusinessException.ofKey(429, ERROR_LOGIN_IP_RATE_LIMITED, "auth.login_ip_limited_seconds", Math.max(1, ttlSeconds));
            }
            throw BusinessException.ofKey(429, ERROR_LOGIN_IP_RATE_LIMITED, "auth.login_ip_limited_later");
        }

        String rateKey = LOGIN_IP_RATE_PREFIX + normalizedIp;
        Long current = stringRedisTemplate.opsForValue().increment(rateKey);
        if (current != null && current == 1L) {
            stringRedisTemplate.expire(rateKey, Duration.ofSeconds(loginIpRateLimitWindowSeconds));
        }
        if (current != null && current > loginIpRateLimitMaxRequests) {
            stringRedisTemplate.opsForValue().set(lockKey, "1", Duration.ofSeconds(loginIpRateLimitLockSeconds));
            stringRedisTemplate.delete(rateKey);
            throw BusinessException.ofKey(429, ERROR_LOGIN_IP_RATE_LIMITED, "auth.login_ip_limited_seconds", Math.max(1, loginIpRateLimitLockSeconds));
        }
    }

    public void recordLoginFailure(String account) {
        String normalizedAccount = normalizeAccount(account);
        if (!StringUtils.hasText(normalizedAccount)) {
            return;
        }
        String countKey = LOGIN_FAIL_COUNT_PREFIX + normalizedAccount;
        Long current = stringRedisTemplate.opsForValue().increment(countKey);
        if (current != null && current == 1L) {
            stringRedisTemplate.expire(countKey, Duration.ofMinutes(loginFailWindowMinutes));
        }
        if (current != null && current >= loginLockMaxFailures) {
            String lockKey = LOGIN_LOCK_PREFIX + normalizedAccount;
            stringRedisTemplate.opsForValue().set(lockKey, "1", Duration.ofMinutes(loginLockMinutes));
            stringRedisTemplate.delete(countKey);
        }
    }

    public void clearLoginFailures(String account) {
        String normalizedAccount = normalizeAccount(account);
        if (!StringUtils.hasText(normalizedAccount)) {
            return;
        }
        stringRedisTemplate.delete(LOGIN_FAIL_COUNT_PREFIX + normalizedAccount);
        stringRedisTemplate.delete(LOGIN_LOCK_PREFIX + normalizedAccount);
    }

    private String normalizeAccount(String account) {
        return account == null ? "" : account.trim().toLowerCase();
    }

    private String normalizeClientIp(String clientIp) {
        return clientIp == null ? "" : clientIp.trim().toLowerCase();
    }
}
