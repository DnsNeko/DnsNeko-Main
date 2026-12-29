package com.dnsneko.backend.service;

import com.dnsneko.backend.config.RedisCacheConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserDashboardCacheService {

    private final CacheManager cacheManager;

    public void evictUserDashboard(Long userId) {
        if (userId == null) {
            return;
        }
        Cache cache = cacheManager.getCache(RedisCacheConfig.USER_DASHBOARD_CACHE);
        if (cache == null) {
            return;
        }
        cache.evict(userId);
    }

    public void evictUserDashboards(Long... userIds) {
        if (userIds == null) {
            return;
        }
        for (Long userId : userIds) {
            evictUserDashboard(userId);
        }
    }
}
