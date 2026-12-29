package com.dnsneko.backend.service;

import com.dnsneko.backend.config.RedisCacheConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DnsApiCacheService {

    private final CacheManager cacheManager;
    private final ExternalDomainCacheService externalDomainCacheService;

    public void evictDnsDataCaches() {
        clear(RedisCacheConfig.DNS_API_DOMAIN_LIST_CACHE);
        clear(RedisCacheConfig.DNS_API_DOMAIN_DETAIL_CACHE);
        clear(RedisCacheConfig.DNS_API_RECORD_LIST_CACHE);
        externalDomainCacheService.evictAllQueryCaches();
    }

    private void clear(String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
        }
    }
}
