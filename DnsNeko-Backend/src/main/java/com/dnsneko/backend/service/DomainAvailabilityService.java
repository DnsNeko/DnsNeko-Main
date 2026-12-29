package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.config.I18nConfig;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.mapper.RootDomainMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.util.I18nUtil;
import com.dnsneko.backend.vo.DomainAvailabilityResultVO;
import com.dnsneko.backend.vo.DomainAvailabilitySearchVO;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.net.IDN;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class DomainAvailabilityService {

    private final RootDomainMapper rootDomainMapper;
    private final SubdomainMapper subdomainMapper;
    private final SystemConfigService systemConfigService;

    @Cacheable(cacheNames = RedisCacheConfig.DOMAIN_AVAILABILITY_SEARCH_CACHE, key = "#prefix.trim().toLowerCase() + ':' + #language", unless = "#result == null")
    public DomainAvailabilitySearchVO search(String prefix, String language) {
        String normalizedPrefix = prefix == null ? "" : prefix.trim().toLowerCase();
        Locale locale = I18nConfig.toSupportedLocale(language);
        List<RootDomain> rootDomains = rootDomainMapper.selectList(new LambdaQueryWrapper<RootDomain>()
                .eq(RootDomain::getStatus, 0)
                .eq(RootDomain::getIsHidden, 0)
                .orderByAsc(RootDomain::getDisplayOrder));

        List<DomainAvailabilityResultVO> results = rootDomains.stream()
                .map(rootDomain -> buildResult(normalizedPrefix, rootDomain, locale))
                .toList();

        DomainAvailabilitySearchVO vo = new DomainAvailabilitySearchVO();
        vo.setPrefix(normalizedPrefix);
        vo.setResults(results);
        return vo;
    }

    private DomainAvailabilityResultVO buildResult(String prefix, RootDomain rootDomain, Locale locale) {
        DomainAvailabilityResultVO vo = new DomainAvailabilityResultVO();
        vo.setRootDomainId(rootDomain.getId());
        vo.setRootDomain(rootDomain.getDomain());
        vo.setFullDomain(prefix + "." + rootDomain.getDomain());
        vo.setAllowRegister(rootDomain.getAllowRegister());
        vo.setRegisterTier(rootDomain.getRegisterTier() == null ? 0 : rootDomain.getRegisterTier());
        vo.setRegisterDuration(rootDomain.getRegisterDuration());
        vo.setRenewDays(rootDomain.getRenewDays());

        String unavailableReason = validate(prefix, rootDomain, locale);
        if (unavailableReason == null) {
            long count = subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>()
                    .eq(Subdomain::getFullDomain, vo.getFullDomain()));
            if (count > 0) {
                unavailableReason = I18nUtil.get(locale, "domain.availability.registered");
            }
        }

        vo.setAvailable(unavailableReason == null);
        vo.setReason(unavailableReason == null
                ? I18nUtil.get(locale, "domain.availability.available")
                : unavailableReason);
        return vo;
    }

    private String validate(String prefix, RootDomain rootDomain, Locale locale) {
        if (prefix == null || prefix.isBlank()) {
            return I18nUtil.get(locale, "domain.availability.prefix_empty");
        }
        String normalizedPrefix = prefix.trim().toLowerCase();
        String unicodePrefix;
        try {
            unicodePrefix = IDN.toUnicode(normalizedPrefix);
        } catch (Exception e) {
            unicodePrefix = normalizedPrefix;
        }
        String lengthRangeStr = systemConfigService.getConfigValue("prefix_length_range");
        int minLength = 2;
        int maxLength = 63;
        if (lengthRangeStr != null && lengthRangeStr.matches("^\\d+-\\d+$")) {
            String[] parts = lengthRangeStr.split("-");
            minLength = Math.max(1, Math.min(Integer.parseInt(parts[0]), 63));
            maxLength = Math.max(1, Math.min(Integer.parseInt(parts[1]), 63));
            if (minLength > maxLength) {
                minLength = 2;
                maxLength = 63;
            }
        }
        if (prefix.length() < minLength) {
            return I18nUtil.get(locale, "domain.availability.prefix_too_short", minLength);
        }
        if (prefix.length() > maxLength) {
            return I18nUtil.get(locale, "domain.availability.prefix_too_long", maxLength);
        }
        if (!"true".equals(systemConfigService.getConfigValue("allow_special_chars"))) {
            if (!normalizedPrefix.matches("^[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?$")) {
                return I18nUtil.get(locale, "domain.availability.prefix_charset");
            }
            if (normalizedPrefix.startsWith("xn--")) {
                return I18nUtil.get(locale, "domain.availability.idn_disabled");
            }
        }
        if (rootDomain.getAllowRegister() == null || rootDomain.getAllowRegister() != 1) {
            return I18nUtil.get(locale, "domain.availability.suffix_disabled");
        }
        if (rootDomain.getProviderMaxSubdomainLevel() != null && rootDomain.getProviderMaxSubdomainLevel() > 0
                && prefix.split("\\.").length > rootDomain.getProviderMaxSubdomainLevel()) {
            return I18nUtil.get(locale, "domain.availability.max_level", rootDomain.getProviderMaxSubdomainLevel());
        }
        String blackKeywordsStr = systemConfigService.getConfigValue("black_keywords");
        if (blackKeywordsStr != null && !blackKeywordsStr.trim().isEmpty()) {
            for (String keyword : blackKeywordsStr.split(",")) {
                String kw = keyword.trim().toLowerCase();
                if (kw.equals(normalizedPrefix) || kw.equals(unicodePrefix.toLowerCase())) {
                    return I18nUtil.get(locale, "domain.availability.temporarily_unavailable");
                }
            }
        }
        return null;
    }
}
