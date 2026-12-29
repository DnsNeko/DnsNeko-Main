package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.vo.AdminExternalDomainDetailVO;
import com.dnsneko.backend.vo.AdminExternalDomainVO;
import com.dnsneko.backend.vo.CachedPageVO;
import com.dnsneko.backend.vo.DnsRecordVO;
import com.dnsneko.backend.vo.DomainVO;
import com.dnsneko.backend.vo.ExternalDomainDetailVO;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class ExternalDomainCacheService {

    private static final String REDIS_PREFIX = "dnsneko:";

    private final CacheManager cacheManager;
    private final StringRedisTemplate stringRedisTemplate;

    public IPage<DomainVO> getUserDomainList(Long userId, Integer page, Integer size, String keyword, Integer status,
                                             Supplier<IPage<DomainVO>> loader) {
        String key = buildUserListKey(userId, page, size, keyword, status);
        return getPage(RedisCacheConfig.EXTERNAL_DOMAIN_USER_LIST_CACHE, key, loader);
    }

    public ExternalDomainDetailVO getUserDomainDetail(Long userId, Long domainId,
                                                      Supplier<ExternalDomainDetailVO> loader) {
        String key = userId + ":" + domainId;
        return getValue(RedisCacheConfig.EXTERNAL_DOMAIN_DETAIL_CACHE, key, ExternalDomainDetailVO.class, loader);
    }

    public IPage<DnsRecordVO> getUserDnsList(Long userId, Long domainId, Integer page, Integer size,
                                             String type, String line, Integer status, String keyword,
                                             Supplier<IPage<DnsRecordVO>> loader) {
        String key = buildUserDnsListKey(userId, domainId, page, size, type, line, status, keyword);
        return getPage(RedisCacheConfig.EXTERNAL_DOMAIN_DNS_LIST_CACHE, key, loader);
    }

    public IPage<AdminExternalDomainVO> getAdminDomainList(Integer page, Integer size, String keyword, Integer status,
                                                           Supplier<IPage<AdminExternalDomainVO>> loader) {
        String key = buildAdminListKey(page, size, keyword, status);
        return getPage(RedisCacheConfig.EXTERNAL_DOMAIN_ADMIN_LIST_CACHE, key, loader);
    }

    public AdminExternalDomainDetailVO getAdminDomainDetail(Long domainId,
                                                            Supplier<AdminExternalDomainDetailVO> loader) {
        return getValue(RedisCacheConfig.EXTERNAL_DOMAIN_ADMIN_DETAIL_CACHE, String.valueOf(domainId),
                AdminExternalDomainDetailVO.class, loader);
    }

    public IPage<DnsRecordVO> getAdminDnsList(Long domainId, Integer page, Integer size,
                                              String type, String line, Integer status, String keyword,
                                              Supplier<IPage<DnsRecordVO>> loader) {
        String key = buildAdminDnsListKey(domainId, page, size, type, line, status, keyword);
        return getPage(RedisCacheConfig.EXTERNAL_DOMAIN_ADMIN_DNS_LIST_CACHE, key, loader);
    }

    public void evictAfterDomainMutation(Long domainId, Long userId, String domainName) {
        if (userId != null) {
            evictUserDomainCaches(userId, domainId);
        }
        if (domainId != null) {
            evictAdminDomainCaches(domainId);
        }
    }

    public void evictAfterNsStatusChange(Long domainId, Long userId, String domainName) {
        if (userId != null && domainId != null) {
            evict(getCache(RedisCacheConfig.EXTERNAL_DOMAIN_DETAIL_CACHE), userId + ":" + domainId);
            evictUserListCaches(userId);
        }
        if (domainId != null) {
            evict(getCache(RedisCacheConfig.EXTERNAL_DOMAIN_ADMIN_DETAIL_CACHE), String.valueOf(domainId));
            clearCache(RedisCacheConfig.EXTERNAL_DOMAIN_ADMIN_LIST_CACHE);
        }
    }

    public void evictUserDomainCaches(Long userId, Long domainId) {
        evictUserListCaches(userId);
        if (domainId != null) {
            evict(getCache(RedisCacheConfig.EXTERNAL_DOMAIN_DETAIL_CACHE), userId + ":" + domainId);
            evictUserDnsListCaches(userId, domainId);
        }
    }

    public void evictAdminDomainCaches(Long domainId) {
        clearCache(RedisCacheConfig.EXTERNAL_DOMAIN_ADMIN_LIST_CACHE);
        if (domainId != null) {
            evict(getCache(RedisCacheConfig.EXTERNAL_DOMAIN_ADMIN_DETAIL_CACHE), String.valueOf(domainId));
            evictAdminDnsListCaches(domainId);
        }
    }

    public void evictAllQueryCaches() {
        clearCache(RedisCacheConfig.EXTERNAL_DOMAIN_USER_LIST_CACHE);
        clearCache(RedisCacheConfig.EXTERNAL_DOMAIN_DETAIL_CACHE);
        clearCache(RedisCacheConfig.EXTERNAL_DOMAIN_DNS_LIST_CACHE);
        clearCache(RedisCacheConfig.EXTERNAL_DOMAIN_ADMIN_LIST_CACHE);
        clearCache(RedisCacheConfig.EXTERNAL_DOMAIN_ADMIN_DETAIL_CACHE);
        clearCache(RedisCacheConfig.EXTERNAL_DOMAIN_ADMIN_DNS_LIST_CACHE);
    }

    private <T> IPage<T> getPage(String cacheName, String key, Supplier<IPage<T>> loader) {
        Cache cache = getCache(cacheName);
        if (cache != null) {
            CachedPageVO<?> cached = cache.get(key, CachedPageVO.class);
            if (cached != null) {
                @SuppressWarnings("unchecked")
                CachedPageVO<T> typed = (CachedPageVO<T>) cached;
                return typed.toPage();
            }
        }
        IPage<T> loaded = loader.get();
        if (cache != null) {
            cache.put(key, CachedPageVO.from(loaded));
        }
        return loaded;
    }

    private <T> T getValue(String cacheName, String key, Class<T> type, Supplier<T> loader) {
        Cache cache = getCache(cacheName);
        if (cache != null) {
            T cached = cache.get(key, type);
            if (cached != null) {
                return cached;
            }
        }
        T loaded = loader.get();
        if (cache != null && loaded != null) {
            cache.put(key, loaded);
        }
        return loaded;
    }

    private String buildUserListKey(Long userId, Integer page, Integer size, String keyword, Integer status) {
        return userId + ":" + page + ":" + size + ":" + normalize(keyword) + ":" + normalizeStatus(status);
    }

    private String buildUserDnsListKey(Long userId, Long domainId, Integer page, Integer size,
                                       String type, String line, Integer status, String keyword) {
        return userId + ":" + domainId + ":" + page + ":" + size + ":"
                + normalize(type) + ":" + normalize(line) + ":" + normalizeStatus(status) + ":" + normalize(keyword);
    }

    private String buildAdminListKey(Integer page, Integer size, String keyword, Integer status) {
        return page + ":" + size + ":" + normalize(keyword) + ":" + normalizeStatus(status);
    }

    private String buildAdminDnsListKey(Long domainId, Integer page, Integer size,
                                        String type, String line, Integer status, String keyword) {
        return domainId + ":" + page + ":" + size + ":"
                + normalize(type) + ":" + normalize(line) + ":" + normalizeStatus(status) + ":" + normalize(keyword);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private String normalizeStatus(Integer status) {
        return status == null ? "" : String.valueOf(status);
    }

    private void evictUserListCaches(Long userId) {
        evictByPrefix(RedisCacheConfig.EXTERNAL_DOMAIN_USER_LIST_CACHE, userId + ":");
    }

    private void evictUserDnsListCaches(Long userId, Long domainId) {
        evictByPrefix(RedisCacheConfig.EXTERNAL_DOMAIN_DNS_LIST_CACHE, userId + ":" + domainId + ":");
    }

    private void evictAdminDnsListCaches(Long domainId) {
        evictByPrefix(RedisCacheConfig.EXTERNAL_DOMAIN_ADMIN_DNS_LIST_CACHE, domainId + ":");
    }

    private void evictByPrefix(String cacheName, String keyPrefix) {
        String pattern = REDIS_PREFIX + cacheName + ":" + keyPrefix + "*";
        Set<String> keys = stringRedisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            stringRedisTemplate.delete(keys);
        }
    }

    private Cache getCache(String cacheName) {
        return cacheManager.getCache(cacheName);
    }

    private void evict(Cache cache, Object key) {
        if (cache != null && key != null) {
            cache.evict(key);
        }
    }

    private void clearCache(String cacheName) {
        Cache cache = getCache(cacheName);
        if (cache != null) {
            cache.clear();
        }
    }
}
