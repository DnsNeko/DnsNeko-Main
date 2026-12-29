package com.dnsneko.backend.service;

import com.dnsneko.backend.config.RedisCacheConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DomainAvailabilityCacheService {

    private final CacheManager cacheManager;

    public void clearAll() {
        Cache cache = cacheManager.getCache(RedisCacheConfig.DOMAIN_AVAILABILITY_SEARCH_CACHE);
        if (cache != null) {
            cache.clear();
        }
    }
}
