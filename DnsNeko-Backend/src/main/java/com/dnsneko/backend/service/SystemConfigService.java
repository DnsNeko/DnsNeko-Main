package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.entity.SystemConfig;
import com.dnsneko.backend.enums.ExternalDomainDnsQueryProvider;
import com.dnsneko.backend.mapper.SystemConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 系统配置服务类
 */
@Service
@RequiredArgsConstructor
public class SystemConfigService {

    private static final String REMOVED_PLATFORM_ABUSE_EMAIL_KEY = "platform_abuse_report_email";
    private static final Set<String> SHOP_CONFIG_KEYS = Set.of(
            "shop_enabled",
            "shop_promotion_enabled",
            "shop_promotion_stars_min",
            "shop_promotion_stars_max",
            "shop_price_domain_quota",
            "shop_price_domain_renew_year",
            "shop_price_self_verification_unlock",
            "shop_invite_enabled",
            "shop_invite_stars_inviter",
            "shop_invite_stars_invitee"
    );

    private final SystemConfigMapper systemConfigMapper;
    private final ShopCacheService shopCacheService;
    private final ExternalDomainCacheService externalDomainCacheService;

    /**
     * 获取所有配置
     */
    @Cacheable(cacheNames = RedisCacheConfig.SYSTEM_CONFIG_LIST_CACHE, key = "'all'")
    public List<SystemConfig> getAllConfigs() {
        LambdaQueryWrapper<SystemConfig> query = new LambdaQueryWrapper<>();
        query.ne(SystemConfig::getConfigKey, REMOVED_PLATFORM_ABUSE_EMAIL_KEY);
        query.orderByAsc(SystemConfig::getSortOrder);
        return systemConfigMapper.selectList(query);
    }

    /**
     * 获取指定分类配置
     */
    @Cacheable(cacheNames = RedisCacheConfig.SYSTEM_CONFIG_LIST_CACHE, key = "'category:' + #category", unless = "#result == null")
    public List<SystemConfig> getConfigsByCategory(String category) {
        LambdaQueryWrapper<SystemConfig> query = new LambdaQueryWrapper<>();
        query.eq(SystemConfig::getCategory, category);
        query.ne(SystemConfig::getConfigKey, REMOVED_PLATFORM_ABUSE_EMAIL_KEY);
        return systemConfigMapper.selectList(query);
    }

    /**
     * 更新配置
     */
    @Transactional(rollbackFor = Exception.class)
    @Caching(evict = {
            @CacheEvict(cacheNames = RedisCacheConfig.SYSTEM_CONFIG_VALUE_CACHE, allEntries = true),
            @CacheEvict(cacheNames = RedisCacheConfig.SYSTEM_CONFIG_LIST_CACHE, allEntries = true),
            @CacheEvict(cacheNames = RedisCacheConfig.SYSTEM_CONFIG_PUBLIC_CACHE, allEntries = true),
            @CacheEvict(cacheNames = RedisCacheConfig.MAIL_CONFIG_CACHE, allEntries = true)
    })
    public void updateConfigs(Map<String, String> configs) {
        boolean shopConfigChanged = false;
        boolean externalDomainConfigChanged = false;
        for (Map.Entry<String, String> entry : configs.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();

            if (SHOP_CONFIG_KEYS.contains(key)) {
                shopConfigChanged = true;
            }
            if (RedisCacheConfig.isExternalDomainConfigKey(key)) {
                externalDomainConfigChanged = true;
            }
            
            LambdaQueryWrapper<SystemConfig> query = new LambdaQueryWrapper<>();
            query.eq(SystemConfig::getConfigKey, key);
            SystemConfig config = systemConfigMapper.selectOne(query);
            
            if (config != null) {
                config.setConfigValue(value);
                systemConfigMapper.updateById(config);
            } else {
                // 如果配置不存在，可以选择忽略或新建（这里选择新建，虽然通常配置项是固定的）
                // 建议只更新存在的配置
            }
        }
        if (shopConfigChanged) {
            shopCacheService.evictAllShopCaches();
        }
        if (externalDomainConfigChanged) {
            externalDomainCacheService.evictAllQueryCaches();
        }
    }
    
    /**
     * 获取单个配置值
     */
    @Cacheable(cacheNames = RedisCacheConfig.SYSTEM_CONFIG_VALUE_CACHE, key = "#key", unless = "#result == null || #result.isBlank()")
    public String getConfigValue(String key) {
        LambdaQueryWrapper<SystemConfig> query = new LambdaQueryWrapper<>();
        query.eq(SystemConfig::getConfigKey, key);
        SystemConfig config = systemConfigMapper.selectOne(query);
        return config != null ? config.getConfigValue() : null;
    }

    public int getIntConfigValue(String key, int defaultValue) {
        String value = getConfigValue(key);
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    /**
     * 获取公开配置
     */
    @Cacheable(cacheNames = RedisCacheConfig.SYSTEM_CONFIG_PUBLIC_CACHE, key = "'public'")
    public Map<String, String> getPublicConfigs() {
        // 定义公开的配置项 Key
        // 例如：网站名称、是否开放注册、备案号等
        List<String> publicKeys = List.of("site_name", "site_url", "site_description", "allow_register",
                "login_verification_enabled", "allow_user_two_factor",
                "admin_login_verification_enabled",
                "allow_all_email_register", "allowed_email_suffixes",
                "email_change_interval_days",
                "require_application_reason", "prefix_length_range", "allow_special_chars", "subdomain_dns_record_limit",
                "turnstile_enabled", "captcha_provider", "turnstile_site_key", "turnstile_pages",
                "frontend_abuse_report_enabled", "frontend_login_notice_enabled", "frontend_login_notice_content",
                "frontend_scroll_notice_enabled", "frontend_scroll_notice_content", "frontend_dns_query_stats_enabled",
                "dns_api_enabled", "dns_api_account_rate_limit", "dns_api_ip_rate_limit", "dns_api_rate_limit_window_seconds",
                "self_service_verification_enabled",
                "shop_enabled", "shop_promotion_enabled",
                "shop_promotion_stars_min", "shop_promotion_stars_max",
                "shop_invite_enabled", "shop_invite_stars_inviter", "shop_invite_stars_invitee",
                "external_domain_enabled", "external_domain_time_display",
                "advanced_domain_github_verify_enabled", "advanced_domain_github_min_account_years");
        
        LambdaQueryWrapper<SystemConfig> query = new LambdaQueryWrapper<>();
        query.in(SystemConfig::getConfigKey, publicKeys);
        
        return systemConfigMapper.selectList(query).stream()
                .collect(Collectors.toMap(SystemConfig::getConfigKey, SystemConfig::getConfigValue));
    }

    public boolean isExternalDomainEnabled() {
        return "true".equalsIgnoreCase(getConfigValue("external_domain_enabled"));
    }

    public boolean isExternalDomainContentReviewEnabled() {
        return "true".equalsIgnoreCase(getConfigValue("external_domain_content_review_enabled"));
    }

    public Long getExternalDomainUpstreamAccountId() {
        String value = getConfigValue("external_domain_upstream_account_id");
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public List<String> getExternalDomainNsServers() {
        return com.dnsneko.backend.util.ExternalDomainNameUtil.parseNsServers(getConfigValue("external_domain_ns_servers"));
    }

    public String getExternalDomainSoaAdminEmail() {
        String email = getConfigValue("external_domain_soa_admin_email");
        return email != null ? email.trim() : "hostmaster.dnsneko.com";
    }

    public ExternalDomainDnsQueryProvider getExternalDomainDnsQueryPrimary() {
        return ExternalDomainDnsQueryProvider.fromConfig(
                getConfigValue("external_domain_dns_query_primary"),
                ExternalDomainDnsQueryProvider.LOCAL
        );
    }

    public ExternalDomainDnsQueryProvider getExternalDomainDnsQueryFallback() {
        return ExternalDomainDnsQueryProvider.fromConfig(
                getConfigValue("external_domain_dns_query_fallback"),
                ExternalDomainDnsQueryProvider.NONE
        );
    }

    public boolean isEAliasEnabled() {
        String value = getConfigValue("dns_resolution_e_alias_enabled");
        return value == null || value.isBlank() || "true".equalsIgnoreCase(value.trim());
    }

    public boolean isAliasEnabled() {
        String value = getConfigValue("dns_resolution_alias_enabled");
        return value == null || value.isBlank() || "true".equalsIgnoreCase(value.trim());
    }

    public int getAliasFamilyPerDomainLimit() {
        return getIntConfigValue("dns_resolution_alias_family_limit", 10);
    }

    public ExternalDomainDnsQueryProvider getEAliasDnsQueryPrimary() {
        return ExternalDomainDnsQueryProvider.fromConfig(
                getConfigValue("e_alias_dns_query_primary"),
                ExternalDomainDnsQueryProvider.LOCAL
        );
    }

    public ExternalDomainDnsQueryProvider getEAliasDnsQueryFallback() {
        return ExternalDomainDnsQueryProvider.fromConfig(
                getConfigValue("e_alias_dns_query_fallback"),
                ExternalDomainDnsQueryProvider.NONE
        );
    }

    public String getAdvancedDomainGithubCallbackUrl() {
        String configured = getConfigValue("advanced_domain_github_callback_url");
        if (StringUtils.hasText(configured)) {
            return configured.trim();
        }
        String siteUrl = getConfigValue("site_url");
        if (!StringUtils.hasText(siteUrl)) {
            return null;
        }
        String base = siteUrl.trim();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/api/github/binding/callback";
    }
}
