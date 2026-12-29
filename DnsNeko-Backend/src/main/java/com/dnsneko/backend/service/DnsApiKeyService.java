package com.dnsneko.backend.service;

import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.entity.UserDnsApiKey;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.mapper.UserDnsApiKeyMapper;
import com.dnsneko.backend.vo.DnsApiAuthResult;
import com.dnsneko.backend.vo.DnsApiKeyVO;
import com.dnsneko.backend.util.IpUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DnsApiKeyService {

    private static final String API_KEY_PREFIX = "dnk_";
    private static final int DEFAULT_ACCOUNT_LIMIT = 120;
    private static final int DEFAULT_IP_LIMIT = 300;
    private static final int DEFAULT_WINDOW_SECONDS = 60;
    private static final String MAIL_PUSH_KEY_DNS_API_CHANGED = "dns_api_changed";
    private static final DateTimeFormatter NOTIFICATION_MINUTE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private final UserDnsApiKeyMapper userDnsApiKeyMapper;
    private final UserMapper userMapper;
    private final SystemConfigService systemConfigService;
    private final IpRateLimitService ipRateLimitService;
    private final SecurityThrottleService securityThrottleService;
    private final CacheManager cacheManager;
    private final NotificationService notificationService;

    public DnsApiKeyVO getStatus(Long userId) {
        UserDnsApiKey key = getByUserId(userId);
        DnsApiKeyVO vo = buildBaseStatus();
        if (key != null) {
            vo.setUserEnabled(key.getEnabled() != null && key.getEnabled() == 1);
            vo.setHasApiKey(true);
            vo.setKeyPrefix(key.getKeyPrefix());
            vo.setLastUsedAt(key.getLastUsedAt());
            vo.setLastUsedIp(key.getLastUsedIp());
        } else {
            vo.setUserEnabled(false);
            vo.setHasApiKey(false);
        }
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public DnsApiKeyVO generate(Long userId) {
        if (!isSystemEnabled()) {
            throw BusinessException.of(403, "DNS_API_DISABLED");
        }
        securityThrottleService.ensureAccountActionAllowed(userId, "dns-api-key-generate", 1, 60, "DNS_API_KEY_GENERATE_RATE_LIMITED", "API Key更换操作过于频繁，请1分钟后再试");
        String plainKey = API_KEY_PREFIX + RandomUtil.randomString(48);
        String hash = hashApiKey(plainKey);
        String keyPrefix = plainKey.substring(0, Math.min(12, plainKey.length()));
        UserDnsApiKey key = getByUserId(userId);
        String oldHash = key == null ? null : key.getKeyHash();
        if (key == null) {
            key = new UserDnsApiKey();
            key.setUserId(userId);
            key.setEnabled(1);
            key.setKeyPrefix(keyPrefix);
            key.setKeyHash(hash);
            userDnsApiKeyMapper.insert(key);
        } else {
            key.setEnabled(1);
            key.setKeyPrefix(keyPrefix);
            key.setKeyHash(hash);
            userDnsApiKeyMapper.updateById(key);
        }
        clearAuthCache(userId, oldHash);
        clearAuthCache(userId, hash);
        notifyDnsApiChanged(userId, "更换API Key");
        DnsApiKeyVO vo = getStatus(userId);
        vo.setPlainApiKey(plainKey);
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public DnsApiKeyVO updateEnabled(Long userId, boolean enabled) {
        securityThrottleService.ensureAccountActionAllowed(userId, "dns-api-enabled-toggle", 5, 60, "DNS_API_ENABLED_RATE_LIMITED", "DNS API启用状态操作过于频繁，请稍后再试");
        UserDnsApiKey key = getByUserId(userId);
        if (key == null) {
            throw BusinessException.keyed(400, "dns_api.key_required");
        }
        boolean changed = key.getEnabled() == null || key.getEnabled() != (enabled ? 1 : 0);
        key.setEnabled(enabled ? 1 : 0);
        userDnsApiKeyMapper.updateById(key);
        clearAuthCache(userId, key.getKeyHash());
        if (changed) {
            notifyDnsApiChanged(userId, enabled ? "启用DNS API" : "禁用DNS API");
        }
        return getStatus(userId);
    }

    public DnsApiAuthResult authenticate(HttpServletRequest request) {
        if (!isSystemEnabled()) {
            throw BusinessException.of(403, "DNS_API_DISABLED");
        }
        String apiKey = extractApiKey(request);
        if (!StringUtils.hasText(apiKey)) {
            throw BusinessException.of(401, "DNS_API_KEY_MISSING");
        }
        String username = extractUsername(request);
        if (!StringUtils.hasText(username)) {
            throw BusinessException.of(401, "DNS_API_USERNAME_MISSING");
        }
        UserDnsApiKey key = getKeyForAuth(username, apiKey);
        String ip = IpUtil.getClientIp(request);
        int accountLimit = getAccountLimit();
        int ipLimit = getIpLimit();
        int windowSeconds = getWindowSeconds();
        ipRateLimitService.ensureAllowed("dns-api", ip, ipLimit, windowSeconds, "DNS API请求过于频繁，请稍后再试");
        securityThrottleService.ensureAccountActionAllowed(key.getUserId(), "dns-api", accountLimit, windowSeconds, "DNS_API_ACCOUNT_RATE_LIMITED", "DNS API账号请求过于频繁，请稍后再试");
        
        // Debounce DB updates to at most once per minute per key
        LocalDateTime now = LocalDateTime.now();
        if (key.getLastUsedAt() == null || key.getLastUsedAt().plusMinutes(1).isBefore(now) || !ip.equals(key.getLastUsedIp())) {
            key.setLastUsedAt(now);
            key.setLastUsedIp(ip);
            userDnsApiKeyMapper.updateById(key);
        }
        
        DnsApiAuthResult result = new DnsApiAuthResult();
        result.setUserId(key.getUserId());
        result.setKeyId(key.getId());
        return result;
    }

    public boolean testKey(String username, String apiKey) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(apiKey)) {
            return false;
        }
        try {
            getKeyForAuth(username, apiKey);
            return true;
        } catch (BusinessException e) {
            return false;
        }
    }

    public boolean isSystemEnabled() {
        return "true".equals(systemConfigService.getConfigValue("dns_api_enabled"));
    }

    public int getAccountLimit() {
        return systemConfigService.getIntConfigValue("dns_api_account_rate_limit", DEFAULT_ACCOUNT_LIMIT);
    }

    public int getIpLimit() {
        return systemConfigService.getIntConfigValue("dns_api_ip_rate_limit", DEFAULT_IP_LIMIT);
    }

    public int getWindowSeconds() {
        return systemConfigService.getIntConfigValue("dns_api_rate_limit_window_seconds", DEFAULT_WINDOW_SECONDS);
    }

    private DnsApiKeyVO buildBaseStatus() {
        DnsApiKeyVO vo = new DnsApiKeyVO();
        vo.setSystemEnabled(isSystemEnabled());
        vo.setAccountLimit(getAccountLimit());
        vo.setIpLimit(getIpLimit());
        vo.setWindowSeconds(getWindowSeconds());
        return vo;
    }

    private UserDnsApiKey getByUserId(Long userId) {
        return userDnsApiKeyMapper.selectOne(new LambdaQueryWrapper<UserDnsApiKey>()
                .eq(UserDnsApiKey::getUserId, userId));
    }

    private UserDnsApiKey getKeyForAuth(String username, String apiKey) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username)
                .eq(User::getDeleted, 0));
        if (user == null) {
            throw BusinessException.of(401, "DNS_API_AUTH_INVALID");
        }
        String authCacheKey = buildAuthCacheKey(user.getId(), apiKey);
        Cache cache = cacheManager.getCache(RedisCacheConfig.DNS_API_KEY_AUTH_CACHE);
        if (cache != null) {
            UserDnsApiKey cached = cache.get(authCacheKey, UserDnsApiKey.class);
            if (cached != null) {
                return cached;
            }
        }
        UserDnsApiKey key = userDnsApiKeyMapper.selectOne(new LambdaQueryWrapper<UserDnsApiKey>()
                .eq(UserDnsApiKey::getUserId, user.getId())
                .eq(UserDnsApiKey::getKeyHash, hashApiKey(apiKey)));
        if (key == null || key.getEnabled() == null || key.getEnabled() != 1) {
            throw BusinessException.of(401, "DNS_API_AUTH_INVALID");
        }
        if (cache != null) {
            cache.put(authCacheKey, key);
        }
        return key;
    }

    private void clearAuthCache(Long userId, String keyHash) {
        Cache cache = cacheManager.getCache(RedisCacheConfig.DNS_API_KEY_AUTH_CACHE);
        if (cache != null && StringUtils.hasText(keyHash)) {
            cache.evict(userId + ":" + keyHash);
        }
    }

    private String buildAuthCacheKey(Long userId, String apiKey) {
        return userId + ":" + hashApiKey(apiKey);
    }

    private void notifyDnsApiChanged(Long userId, String operation) {
        LocalDateTime now = LocalDateTime.now();
        String uniqueTag = "dns-api-changed:" + operation + ":" + now.format(NOTIFICATION_MINUTE_FORMATTER);
        notificationService.notifyUserByTemplate(userId, "dns_api_changed", Map.of(
                "operation", operation,
                "changedAt", now
        ), MAIL_PUSH_KEY_DNS_API_CHANGED, uniqueTag);
    }

    private String extractApiKey(HttpServletRequest request) {
        String apiKey = request.getHeader("X-DNSNEKO-API-KEY");
        if (!StringUtils.hasText(apiKey)) {
            String authHeader = request.getHeader("Authorization");
            if (StringUtils.hasText(authHeader) && authHeader.toLowerCase().startsWith("bearer ")) {
                apiKey = authHeader.substring(7);
            }
        }
        return StringUtils.hasText(apiKey) ? apiKey.trim() : null;
    }

    private String extractUsername(HttpServletRequest request) {
        String username = request.getHeader("X-DNSNEKO-USERNAME");
        return StringUtils.hasText(username) ? username.trim() : null;
    }

    private String hashApiKey(String apiKey) {
        return DigestUtils.md5DigestAsHex(apiKey.getBytes(StandardCharsets.UTF_8));
    }
}
