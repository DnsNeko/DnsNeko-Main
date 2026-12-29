package com.dnsneko.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalDomainDnssecCacheService {

    private static final String KEY_PREFIX = "dnsneko:external-domain:dnssec-ds:";
    private static final Duration CACHE_TTL = Duration.ofDays(30);
    private static final TypeReference<List<String>> DS_LIST_TYPE = new TypeReference<>() {
    };

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public Optional<List<String>> getDsRecords(Long domainId) {
        if (domainId == null) {
            return Optional.empty();
        }
        try {
            String value = stringRedisTemplate.opsForValue().get(buildKey(domainId));
            if (!StringUtils.hasText(value)) {
                return Optional.empty();
            }
            List<String> records = objectMapper.readValue(value, DS_LIST_TYPE);
            return Optional.of(records != null ? records : Collections.emptyList());
        } catch (Exception e) {
            log.warn("读取外部域名 DS 缓存失败 domainId={} error={}", domainId, e.getMessage());
            return Optional.empty();
        }
    }

    public void putDsRecords(Long domainId, List<String> dsRecords) {
        if (domainId == null) {
            return;
        }
        try {
            List<String> safeRecords = dsRecords != null ? dsRecords : Collections.emptyList();
            stringRedisTemplate.opsForValue().set(
                    buildKey(domainId),
                    objectMapper.writeValueAsString(safeRecords),
                    CACHE_TTL
            );
        } catch (Exception e) {
            log.warn("写入外部域名 DS 缓存失败 domainId={} error={}", domainId, e.getMessage());
        }
    }

    public void evict(Long domainId) {
        if (domainId == null) {
            return;
        }
        try {
            stringRedisTemplate.delete(buildKey(domainId));
        } catch (Exception e) {
            log.warn("清理外部域名 DS 缓存失败 domainId={} error={}", domainId, e.getMessage());
        }
    }

    private String buildKey(Long domainId) {
        return KEY_PREFIX + domainId;
    }
}
