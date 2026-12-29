package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.constant.DomainStatusConstants;
import com.dnsneko.backend.entity.DnsRecord;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.DnsRecordMapper;
import com.dnsneko.backend.mapper.RootDomainMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.vo.WhoisQueryVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Whois 查询服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WhoisService {

    private static final String CACHE_KEY_PREFIX = "dnsneko:whois:query:";
    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    private final RootDomainMapper rootDomainMapper;
    private final SubdomainMapper subdomainMapper;
    private final DnsRecordMapper dnsRecordMapper;
    private final UserMapper userMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public WhoisQueryVO query(String rawDomain) {
        if (!StringUtils.hasText(rawDomain)) {
            throw new BusinessException(400, "请输入要查询的域名");
        }
        String domain = rawDomain.trim().toLowerCase(Locale.ROOT);
        // 去除协议前缀和路径
        if (domain.startsWith("http://")) {
            domain = domain.substring(7);
        } else if (domain.startsWith("https://")) {
            domain = domain.substring(8);
        }
        int slashIdx = domain.indexOf('/');
        if (slashIdx >= 0) {
            domain = domain.substring(0, slashIdx);
        }
        // 去除末尾点
        while (domain.endsWith(".")) {
            domain = domain.substring(0, domain.length() - 1);
        }

        if (!domain.matches("^[a-z0-9.-]+$") || !domain.contains(".")) {
            throw new BusinessException(400, "域名格式不正确");
        }

        // 命中缓存直接返回
        WhoisQueryVO cached = readCache(domain);
        if (cached != null) {
            return cached;
        }

        WhoisQueryVO vo = doQuery(domain);
        writeCache(domain, vo);
        return vo;
    }

    private WhoisQueryVO doQuery(String normalizedDomain) {
        String[] parts = normalizedDomain.split("\\.");
        if (parts.length < 2) {
            throw new BusinessException(400, "域名格式不正确");
        }

        RootDomain rootDomain = findMatchingRootDomain(parts);
        if (rootDomain == null) {
            throw new BusinessException(400, "域名不属于本站");
        }

        int rootLevels = rootDomain.getDomain().split("\\.").length;
        if (parts.length != rootLevels + 1) {
            throw new BusinessException(400, "仅可查询子一级域名");
        }

        Subdomain subdomain = subdomainMapper.selectOne(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getFullDomain, normalizedDomain)
                .last("LIMIT 1"));
        if (subdomain == null) {
            throw new BusinessException(404, "域名未注册");
        }
        Integer subStatus = subdomain.getStatus();
        if (subStatus != null && (subStatus == DomainStatusConstants.AUDITING || subStatus == DomainStatusConstants.CANCELLED)) {
            throw new BusinessException(404, "域名未注册");
        }

        WhoisQueryVO vo = new WhoisQueryVO();
        vo.setDomain(normalizedDomain);
        vo.setStatus(mapStatusText(subStatus));
        vo.setRegisterTime(subdomain.getRegisterTime());
        vo.setExpireTime(subdomain.getExpireTime());

        User user = userMapper.selectById(subdomain.getUserId());
        if (user != null && Integer.valueOf(1).equals(user.getWhoisPublic())) {
            if (StringUtils.hasText(user.getWhoisContactName())) {
                vo.setContactName(user.getWhoisContactName());
            }
            if (StringUtils.hasText(user.getWhoisContactCountry())) {
                vo.setContactCountry(user.getWhoisContactCountry());
            }
            if (StringUtils.hasText(user.getWhoisContactEmail())) {
                vo.setContactEmail(user.getWhoisContactEmail());
            }
            if (StringUtils.hasText(user.getWhoisContactLinks())) {
                vo.setContactLinks(user.getWhoisContactLinks());
            }
        }

        List<String> nameServers = collectNameServers(subdomain.getId(), rootDomain.getNsServers());
        vo.setNameServers(nameServers);

        return vo;
    }

    private WhoisQueryVO readCache(String normalizedDomain) {
        try {
            String value = stringRedisTemplate.opsForValue().get(CACHE_KEY_PREFIX + normalizedDomain);
            if (!StringUtils.hasText(value)) {
                return null;
            }
            return objectMapper.readValue(value, WhoisQueryVO.class);
        } catch (Exception e) {
            log.warn("Whois 缓存读取失败 domain={} error={}", normalizedDomain, e.getMessage());
            return null;
        }
    }

    private void writeCache(String normalizedDomain, WhoisQueryVO vo) {
        try {
            String value = objectMapper.writeValueAsString(vo);
            stringRedisTemplate.opsForValue().set(CACHE_KEY_PREFIX + normalizedDomain, value, CACHE_TTL);
        } catch (Exception e) {
            log.warn("Whois 缓存写入失败 domain={} error={}", normalizedDomain, e.getMessage());
        }
    }

    private RootDomain findMatchingRootDomain(String[] parts) {
        for (int startIdx = 0; startIdx <= parts.length - 2; startIdx++) {
            StringBuilder builder = new StringBuilder();
            for (int i = startIdx; i < parts.length; i++) {
                if (builder.length() > 0) {
                    builder.append('.');
                }
                builder.append(parts[i]);
            }
            String candidate = builder.toString();
            RootDomain matched = rootDomainMapper.selectOne(new LambdaQueryWrapper<RootDomain>()
                    .eq(RootDomain::getDomain, candidate)
                    .last("LIMIT 1"));
            if (matched != null) {
                return matched;
            }
        }
        return null;
    }

    private List<String> collectNameServers(Long subdomainId, String fallbackNsServers) {
        Set<String> result = new LinkedHashSet<>();
        if (subdomainId != null) {
            List<DnsRecord> records = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                    .eq(DnsRecord::getSubdomainId, subdomainId)
                    .eq(DnsRecord::getRecordType, "NS"));
            if (records != null) {
                for (DnsRecord record : records) {
                    Integer recStatus = record.getStatus();
                    if (recStatus != null && recStatus == 0) {
                        continue;
                    }
                    String value = record.getRecordValue();
                    if (StringUtils.hasText(value)) {
                        result.add(value.trim());
                    }
                }
            }
        }

        if (result.isEmpty() && StringUtils.hasText(fallbackNsServers)) {
            Arrays.stream(fallbackNsServers.split("[,\\n\\r]+"))
                    .map(String::trim)
                    .filter(StringUtils::hasText)
                    .forEach(result::add);
        }

        return new ArrayList<>(result);
    }

    private String mapStatusText(Integer status) {
        if (status == null) {
            return "Unknown";
        }
        switch (status) {
            case DomainStatusConstants.NORMAL:
                return "Registered";
            case DomainStatusConstants.FORBIDDEN:
                return "Forbidden";
            case DomainStatusConstants.FROZEN:
                return "Frozen";
            case DomainStatusConstants.BANNED:
                return "Banned";
            case DomainStatusConstants.EXPIRED:
                return "Expired";
            default:
                return "Unknown";
        }
    }
}
