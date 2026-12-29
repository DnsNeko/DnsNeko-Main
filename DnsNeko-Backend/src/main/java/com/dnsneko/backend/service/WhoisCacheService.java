package com.dnsneko.backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * Whois 查询缓存清理工具
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WhoisCacheService {

    private static final String CACHE_KEY_PREFIX = "dnsneko:whois:query:";

    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 清空全部 Whois 查询缓存
     */
    public void evictAll() {
        try {
            Set<String> keys = stringRedisTemplate.keys(CACHE_KEY_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) {
                stringRedisTemplate.delete(keys);
            }
        } catch (Exception e) {
            log.warn("清理 Whois 查询缓存失败 error={}", e.getMessage());
        }
    }
}
