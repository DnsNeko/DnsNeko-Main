package com.dnsneko.backend.service;

import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/**
 * 用户功能解锁状态服务（含 Redis 缓存）
 */
@Service
@RequiredArgsConstructor
public class UserUnlockService {

    private final UserMapper userMapper;
    private final CacheManager cacheManager;

    @Cacheable(cacheNames = RedisCacheConfig.USER_SELF_VERIFICATION_UNLOCK_CACHE, key = "#userId")
    public boolean isSelfVerificationUnlocked(Long userId) {
        if (userId == null) {
            return false;
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            return false;
        }
        return user.getSelfServiceVerificationUnlocked() != null
                && user.getSelfServiceVerificationUnlocked() == 1;
    }

    @CacheEvict(cacheNames = RedisCacheConfig.USER_SELF_VERIFICATION_UNLOCK_CACHE, key = "#userId")
    public void unlockSelfVerification(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return;
        }
        user.setSelfServiceVerificationUnlocked(1);
        userMapper.updateById(user);
    }

    public void evictSelfVerificationUnlockCache(Long userId) {
        if (userId == null) {
            return;
        }
        Cache cache = cacheManager.getCache(RedisCacheConfig.USER_SELF_VERIFICATION_UNLOCK_CACHE);
        if (cache != null) {
            cache.evict(userId);
        }
    }
}
