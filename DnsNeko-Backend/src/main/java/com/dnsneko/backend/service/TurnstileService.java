package com.dnsneko.backend.service;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Turnstile 验证服务
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TurnstileService {

    private final SystemConfigService systemConfigService;

    private static final String TURNSTILE_VERIFY_URL = "https://challenges.cloudflare.com/turnstile/v0/siteverify";
    private static final String HCAPTCHA_VERIFY_URL = "https://api.hcaptcha.com/siteverify";
    private static final String PROVIDER_HCAPTCHA = "hcaptcha";
    private static final String REUSABLE_PAGE_ABUSE_REPORT = "abuse_report";
    private static final String REUSABLE_PAGE_LOGIN = "login";
    private static final String REUSABLE_PAGE_REGISTER = "register";
    private static final long ABUSE_REPORT_REUSE_TTL_SECONDS = 300;
    private static final long AUTH_REUSE_TTL_SECONDS = 120;
    private final Map<String, Long> recentValidationCache = new ConcurrentHashMap<>();

    /**
     * 验证 Token
     * @param token 前端提交的 token
     * @param ip 客户端 IP (可选)
     * @return 是否验证通过
     */
    public boolean verifyToken(String token, String ip) {
        String secretKey = systemConfigService.getConfigValue("turnstile_secret_key");
        if (!StringUtils.hasText(secretKey)) {
            log.error("Captcha secret key is not configured.");
            return false;
        }

        String provider = getCaptchaProvider();
        String verifyUrl = PROVIDER_HCAPTCHA.equals(provider) ? HCAPTCHA_VERIFY_URL : TURNSTILE_VERIFY_URL;
        try {
            HttpRequest request = HttpRequest.post(verifyUrl)
                    .form("secret", secretKey)
                    .form("response", token)
                    .form("remoteip", ip);
            if (PROVIDER_HCAPTCHA.equals(provider)) {
                String siteKey = systemConfigService.getConfigValue("turnstile_site_key");
                if (StringUtils.hasText(siteKey)) {
                    request.form("sitekey", siteKey);
                }
            }
            HttpResponse response = request.timeout(5000).execute();

            String body = response.body();
            if (StringUtils.hasText(body)) {
                JSONObject json = JSONUtil.parseObj(body);
                boolean success = json.getBool("success", false);
                if (!success) {
                    log.warn("Captcha validation failed via {}: {}", provider, body);
                }
                return success;
            }
        } catch (Exception e) {
            log.error("Error verifying captcha token via {}", provider, e);
        }
        return false;
    }

    private String getCaptchaProvider() {
        String provider = systemConfigService.getConfigValue("captcha_provider");
        return PROVIDER_HCAPTCHA.equalsIgnoreCase(provider) ? PROVIDER_HCAPTCHA : "turnstile";
    }

    public boolean canReuseRecentValidation(String pageIdentifier, String ip) {
        if (!isReusablePage(pageIdentifier) || !StringUtils.hasText(ip)) {
            return false;
        }
        clearExpiredCache();
        Long expiredAt = recentValidationCache.get(buildReuseCacheKey(pageIdentifier, ip));
        return expiredAt != null && expiredAt > Instant.now().getEpochSecond();
    }

    public void markValidationPassed(String pageIdentifier, String ip) {
        if (!isReusablePage(pageIdentifier) || !StringUtils.hasText(ip)) {
            return;
        }
        clearExpiredCache();
        recentValidationCache.put(buildReuseCacheKey(pageIdentifier, ip), Instant.now().getEpochSecond() + getReuseTtlSeconds(pageIdentifier));
    }

    private boolean isReusablePage(String pageIdentifier) {
        return REUSABLE_PAGE_ABUSE_REPORT.equals(pageIdentifier)
                || REUSABLE_PAGE_LOGIN.equals(pageIdentifier)
                || REUSABLE_PAGE_REGISTER.equals(pageIdentifier);
    }

    private long getReuseTtlSeconds(String pageIdentifier) {
        if (REUSABLE_PAGE_LOGIN.equals(pageIdentifier) || REUSABLE_PAGE_REGISTER.equals(pageIdentifier)) {
            return AUTH_REUSE_TTL_SECONDS;
        }
        return ABUSE_REPORT_REUSE_TTL_SECONDS;
    }

    private String buildReuseCacheKey(String pageIdentifier, String ip) {
        return pageIdentifier + ":" + ip.trim();
    }

    private void clearExpiredCache() {
        long now = Instant.now().getEpochSecond();
        recentValidationCache.entrySet().removeIf(entry -> entry.getValue() == null || entry.getValue() <= now);
    }

    /**
     * 检查页面是否需要验证
     * @param pageIdentifier 页面标识
     * @return 是否需要验证
     */
    public boolean isValidationRequired(String pageIdentifier) {
        String enabled = systemConfigService.getConfigValue("turnstile_enabled");
        if (!"true".equalsIgnoreCase(enabled)) {
            return false;
        }

        String pagesJson = systemConfigService.getConfigValue("turnstile_pages");
        if (StringUtils.hasText(pagesJson)) {
            try {
                // Use Hutool to parse JSON array
                cn.hutool.json.JSONArray array = JSONUtil.parseArray(pagesJson);
                return array.contains(pageIdentifier);
            } catch (Exception e) {
                log.error("Error parsing turnstile_pages config", e);
            }
        }
        return false;
    }
}
