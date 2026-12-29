package com.dnsneko.backend.service;

import com.dnsneko.backend.config.RedisCacheConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GithubBindingCacheService {

    private final CacheManager cacheManager;

    public void evictUserStatus(Long userId) {
        if (userId == null) {
            return;
        }
        Cache cache = cacheManager.getCache(RedisCacheConfig.GITHUB_BINDING_STATUS_CACHE);
        if (cache != null) {
            cache.evict("user:" + userId);
        }
    }
}
