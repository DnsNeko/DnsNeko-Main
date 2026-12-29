package com.dnsneko.backend.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@Configuration
@EnableCaching
public class RedisCacheConfig {

    public static final String SYSTEM_CONFIG_VALUE_CACHE = "systemConfig:value";
    public static final String SYSTEM_CONFIG_LIST_CACHE = "systemConfig:list";
    public static final String SYSTEM_CONFIG_PUBLIC_CACHE = "systemConfig:public";
    public static final String MAIL_CONFIG_CACHE = "mail:config";
    public static final String ROOT_DOMAIN_LIST_CACHE = "domain:root:list";
    public static final String DOMAIN_AVAILABILITY_SEARCH_CACHE = "domain:availability:search";
    public static final String IP_LOCATION_CACHE = "ip:location:detail";
    public static final String IP_LOCATION_UNKNOWN_CACHE = "ip:location:unknown";
    public static final String DNS_DOMAIN_RESOLVE_CACHE = "dns:domain:resolve";
    public static final String DNS_LOCATION_OVERVIEW_CACHE = "dashboard:dnsLocation:overview";
    public static final String USER_PROFILE_CACHE = "user:profile";
    public static final String USER_MAIL_PREFERENCE_CACHE = "user:mailPreference";
    public static final String USER_RESTRICTION_CACHE = "user:restriction";
    public static final String USER_RESTRICTION_FLAG_CACHE = "user:restriction:flag";
    public static final String USER_STATUS_CACHE = "user:status";
    public static final String USER_DASHBOARD_CACHE = "user:dashboard";
    public static final String USER_DASHBOARD_DNS_ANALYTICS_CACHE = "user:dashboard:dnsAnalytics";
    public static final String DNS_API_KEY_AUTH_CACHE = "dnsApi:key:auth";
    public static final String DNS_API_DOMAIN_LIST_CACHE = "dnsApi:domain:list";
    public static final String DNS_API_DOMAIN_DETAIL_CACHE = "dnsApi:domain:detail";
    public static final String DNS_API_RECORD_LIST_CACHE = "dnsApi:record:list";
    public static final String ADMIN_DASHBOARD_STATS_CACHE = "admin:dashboard:stats";
    public static final String ADMIN_DASHBOARD_OVERVIEW_CACHE = "admin:dashboard:overview";
    public static final String ADMIN_DASHBOARD_STATISTICS_CACHE = "admin:dashboard:statistics";
    public static final String ARTICLE_PUBLIC_LIST_CACHE = "article:public:list";
    public static final String ARTICLE_PUBLIC_DETAIL_CACHE = "article:public:detail";
    public static final String SHOP_OVERVIEW_CACHE = "shop:overview";
    public static final String SHOP_USER_TRANSACTIONS_CACHE = "shop:user:transactions";
    public static final String SHOP_INVITE_RECORDS_CACHE = "shop:invite:records";
    public static final String USER_SELF_VERIFICATION_UNLOCK_CACHE = "user:selfVerificationUnlock";
    public static final String EXTERNAL_DOMAIN_USER_LIST_CACHE = "external:domain:user:list";
    public static final String EXTERNAL_DOMAIN_DETAIL_CACHE = "external:domain:detail";
    public static final String EXTERNAL_DOMAIN_DNS_LIST_CACHE = "external:domain:dns:list";
    public static final String EXTERNAL_DOMAIN_ADMIN_LIST_CACHE = "external:domain:admin:list";
    public static final String EXTERNAL_DOMAIN_ADMIN_DETAIL_CACHE = "external:domain:admin:detail";
    public static final String EXTERNAL_DOMAIN_ADMIN_DNS_LIST_CACHE = "external:domain:admin:dns:list";
    public static final String GITHUB_BINDING_STATUS_CACHE = "github:binding:status";

    private static final Set<String> EXTERNAL_DOMAIN_CONFIG_KEYS = Set.of(
            "external_domain_enabled",
            "external_domain_upstream_account_id",
            "external_domain_ns_servers",
            "external_domain_soa_admin_email",
            "external_domain_soa_ttl",
            "external_domain_soa_refresh",
            "external_domain_soa_retry",
            "external_domain_soa_expire",
            "external_domain_soa_minimum",
            "external_domain_content_review_enabled",
            "external_domain_dns_record_limit",
            "external_domain_dns_query_primary",
            "external_domain_dns_query_fallback",
            "external_domain_time_display"
    );

    @Bean
    public CacheManager cacheManager(RedisConnectionFactory redisConnectionFactory, ObjectMapper objectMapper) {
        ObjectMapper cacheObjectMapper = objectMapper.copy();
        cacheObjectMapper.activateDefaultTyping(
                BasicPolymorphicTypeValidator.builder().allowIfSubType(Object.class).build(),
                ObjectMapper.DefaultTyping.EVERYTHING,
                JsonTypeInfo.As.PROPERTY
        );

        GenericJackson2JsonRedisSerializer valueSerializer = new GenericJackson2JsonRedisSerializer(cacheObjectMapper);
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .disableCachingNullValues()
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(valueSerializer))
                .computePrefixWith(cacheName -> "dnsneko:" + cacheName + ":")
                .entryTtl(Duration.ofMinutes(10));

        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();
        cacheConfigurations.put(SYSTEM_CONFIG_VALUE_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(10)));
        cacheConfigurations.put(SYSTEM_CONFIG_LIST_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(10)));
        cacheConfigurations.put(SYSTEM_CONFIG_PUBLIC_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(10)));
        cacheConfigurations.put(MAIL_CONFIG_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(10)));
        cacheConfigurations.put(ROOT_DOMAIN_LIST_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(15)));
        cacheConfigurations.put(DOMAIN_AVAILABILITY_SEARCH_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(5)));
        cacheConfigurations.put(IP_LOCATION_CACHE, defaultConfig.entryTtl(Duration.ofDays(1)));
        cacheConfigurations.put(IP_LOCATION_UNKNOWN_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(15)));
        cacheConfigurations.put(DNS_DOMAIN_RESOLVE_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(15)));
        cacheConfigurations.put(DNS_LOCATION_OVERVIEW_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(5)));
        cacheConfigurations.put(USER_PROFILE_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(5)));
        cacheConfigurations.put(USER_MAIL_PREFERENCE_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(10)));
        cacheConfigurations.put(USER_RESTRICTION_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(5)));
        cacheConfigurations.put(USER_RESTRICTION_FLAG_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(5)));
        cacheConfigurations.put(USER_STATUS_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(5)));
        cacheConfigurations.put(USER_DASHBOARD_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(2)));
        cacheConfigurations.put(USER_DASHBOARD_DNS_ANALYTICS_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(30)));
        cacheConfigurations.put(DNS_API_KEY_AUTH_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(5)));
        cacheConfigurations.put(DNS_API_DOMAIN_LIST_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(1)));
        cacheConfigurations.put(DNS_API_DOMAIN_DETAIL_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(1)));
        cacheConfigurations.put(DNS_API_RECORD_LIST_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(1)));
        cacheConfigurations.put(ADMIN_DASHBOARD_STATS_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(2)));
        cacheConfigurations.put(ADMIN_DASHBOARD_OVERVIEW_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(2)));
        cacheConfigurations.put(ADMIN_DASHBOARD_STATISTICS_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(3)));
        cacheConfigurations.put(ARTICLE_PUBLIC_LIST_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(5)));
        cacheConfigurations.put(ARTICLE_PUBLIC_DETAIL_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(10)));
        cacheConfigurations.put(SHOP_OVERVIEW_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(2)));
        cacheConfigurations.put(SHOP_USER_TRANSACTIONS_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(1)));
        cacheConfigurations.put(SHOP_INVITE_RECORDS_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(2)));
        cacheConfigurations.put(USER_SELF_VERIFICATION_UNLOCK_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(10)));
        cacheConfigurations.put(EXTERNAL_DOMAIN_USER_LIST_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(1)));
        cacheConfigurations.put(EXTERNAL_DOMAIN_DETAIL_CACHE, defaultConfig.entryTtl(Duration.ofSeconds(30)));
        cacheConfigurations.put(EXTERNAL_DOMAIN_DNS_LIST_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(1)));
        cacheConfigurations.put(EXTERNAL_DOMAIN_ADMIN_LIST_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(2)));
        cacheConfigurations.put(EXTERNAL_DOMAIN_ADMIN_DETAIL_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(2)));
        cacheConfigurations.put(EXTERNAL_DOMAIN_ADMIN_DNS_LIST_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(1)));
        cacheConfigurations.put(GITHUB_BINDING_STATUS_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(5)));

        return RedisCacheManager.builder(redisConnectionFactory)
                .cacheDefaults(defaultConfig)
                .withInitialCacheConfigurations(cacheConfigurations)
                .transactionAware()
                .build();
    }

    public static boolean isExternalDomainConfigKey(String key) {
        return key != null && EXTERNAL_DOMAIN_CONFIG_KEYS.contains(key);
    }
}
