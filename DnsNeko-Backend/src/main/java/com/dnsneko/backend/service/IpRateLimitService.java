package com.dnsneko.backend.service;

import com.dnsneko.backend.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class IpRateLimitService {

    private final StringRedisTemplate stringRedisTemplate;

    public void ensureAllowed(String key, String ip, int limit, int windowSeconds, String message) {
        String safeIp = ip == null || ip.isBlank() ? "unknown" : ip;
        String redisKey = "dnsneko:rate-limit:ip:" + key + ":" + safeIp;
        Long count = stringRedisTemplate.opsForValue().increment(redisKey);
        if (count != null && count == 1) {
            stringRedisTemplate.expire(redisKey, Duration.ofSeconds(windowSeconds));
        }
        if (count != null && count > limit) {
            throw new BusinessException(429, "IP_RATE_LIMITED", message);
        }
    }
}
