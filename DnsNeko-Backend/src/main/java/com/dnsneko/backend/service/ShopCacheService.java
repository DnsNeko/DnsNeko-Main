package com.dnsneko.backend.service;

import com.dnsneko.backend.config.RedisCacheConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

/**
 * 商店 Redis 缓存清理服务
 */
@Service
@RequiredArgsConstructor
public class ShopCacheService {

    private final CacheManager cacheManager;

    public void evictUserShopCache(Long userId) {
        if (userId == null) {
            return;
        }
        evict(RedisCacheConfig.SHOP_OVERVIEW_CACHE, userId);
    }

    public void evictUserTransactionsCache(Long userId) {
        if (userId == null) {
            return;
        }
        clearCache(RedisCacheConfig.SHOP_USER_TRANSACTIONS_CACHE);
    }

    public void evictUserShopCaches(Long userId) {
        evictUserShopCache(userId);
        evictUserTransactionsCache(userId);
    }

    public void evictSelfVerificationUnlockCache(Long userId) {
        evict(RedisCacheConfig.USER_SELF_VERIFICATION_UNLOCK_CACHE, userId);
    }

    public void evictAllShopCaches() {
        clearCache(RedisCacheConfig.SHOP_OVERVIEW_CACHE);
        clearCache(RedisCacheConfig.SHOP_USER_TRANSACTIONS_CACHE);
        clearCache(RedisCacheConfig.SHOP_INVITE_RECORDS_CACHE);
    }

    private void evict(String cacheName, Object key) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.evict(key);
        }
    }

    private void clearCache(String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
        }
    }
}
