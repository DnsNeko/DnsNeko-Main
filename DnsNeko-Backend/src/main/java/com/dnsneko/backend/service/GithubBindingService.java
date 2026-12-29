package com.dnsneko.backend.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.entity.UserGithubBinding;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.UserGithubBindingMapper;
import com.dnsneko.backend.vo.GithubAuthorizeVO;
import com.dnsneko.backend.vo.GithubBindingDetailVO;
import com.dnsneko.backend.vo.GithubBindingStatusVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.entity.UrlEncodedFormEntity;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.HttpHeaders;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.message.BasicNameValuePair;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class GithubBindingService {

    private static final String OAUTH_STATE_PREFIX = "github:oauth:state:";
    private static final Duration OAUTH_STATE_TTL = Duration.ofMinutes(10);

    private final UserGithubBindingMapper userGithubBindingMapper;
    private final SystemConfigService systemConfigService;
    private final GithubBindingCacheService githubBindingCacheService;
    private final StringRedisTemplate stringRedisTemplate;

    public boolean isGithubVerifyEnabled() {
        return "true".equalsIgnoreCase(systemConfigService.getConfigValue("advanced_domain_github_verify_enabled"));
    }

    public int getMinAccountYears() {
        return systemConfigService.getIntConfigValue("advanced_domain_github_min_account_years", 2);
    }

    public LocalDateTime getRequiredCreatedBefore() {
        return LocalDateTime.now().minusYears(getMinAccountYears());
    }

    public String resolveCallbackUrl() {
        String callbackUrl = systemConfigService.getAdvancedDomainGithubCallbackUrl();
        if (!StringUtils.hasText(callbackUrl)) {
            throw new BusinessException(500, "未配置站点地址或 GitHub 回调地址");
        }
        return callbackUrl.trim();
    }

    public String resolveFrontendRedirectBase() {
        String callbackUrl = systemConfigService.getConfigValue("advanced_domain_github_callback_url");
        if (StringUtils.hasText(callbackUrl)) {
            try {
                URI uri = URI.create(callbackUrl.trim());
                if (StringUtils.hasText(uri.getScheme()) && StringUtils.hasText(uri.getHost())) {
                    StringBuilder base = new StringBuilder();
                    base.append(uri.getScheme()).append("://").append(uri.getHost());
                    if (uri.getPort() > 0) {
                        base.append(':').append(uri.getPort());
                    }
                    return base + "/user/domain/apply";
                }
            } catch (Exception ex) {
                log.warn("Failed to derive frontend redirect from callback url: {}", callbackUrl, ex);
            }
        }

        String siteUrl = systemConfigService.getConfigValue("site_url");
        if (!StringUtils.hasText(siteUrl)) {
            return "/user/domain/apply";
        }
        String base = siteUrl.trim();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/user/domain/apply";
    }

    /**
     * 后台用户详情：返回完整 GitHub 绑定信息（不含 rawProfileJson）
     */
    public GithubBindingDetailVO getBindingDetail(Long userId) {
        GithubBindingDetailVO vo = new GithubBindingDetailVO();
        UserGithubBinding binding = findByUserId(userId);
        if (binding == null) {
            vo.setBound(false);
            vo.setValid(false);
            return vo;
        }
        BeanUtil.copyProperties(binding, vo);
        vo.setBound(true);
        vo.setValid(resolveBindingInvalidReason(binding) == null);
        return vo;
    }

    @Cacheable(cacheNames = RedisCacheConfig.GITHUB_BINDING_STATUS_CACHE, key = "'user:' + #userId", unless = "#result == null")
    public GithubBindingStatusVO getBindingStatus(Long userId) {
        GithubBindingStatusVO vo = new GithubBindingStatusVO();
        vo.setVerifyEnabled(isGithubVerifyEnabled());
        vo.setMinAccountYears(getMinAccountYears());
        vo.setRequiredCreatedBefore(getRequiredCreatedBefore());

        UserGithubBinding binding = findByUserId(userId);
        if (binding == null) {
            vo.setBound(false);
            vo.setValid(false);
            vo.setMessage("未绑定 GitHub 账号");
            return vo;
        }

        fillBindingInfo(vo, binding);
        vo.setBound(true);
        String invalidReason = resolveBindingInvalidReason(binding);
        boolean valid = invalidReason == null;
        vo.setValid(valid);
        vo.setMessage(valid ? "已绑定有效 GitHub 账号" : invalidReason);
        return vo;
    }

    public GithubAuthorizeVO createAuthorizeUrl(Long userId) {
        if (!isGithubVerifyEnabled()) {
            throw new BusinessException(400, "当前未启用 GitHub 账号验证");
        }
        String clientId = systemConfigService.getConfigValue("advanced_domain_github_client_id");
        if (!StringUtils.hasText(clientId)) {
            throw new BusinessException(500, "GitHub OAuth 未配置 Client ID");
        }

        String callbackUrl = resolveCallbackUrl();
        String state = UUID.randomUUID().toString().replace("-", "");
        JSONObject statePayload = new JSONObject();
        statePayload.set("userId", userId);
        statePayload.set("redirectUri", callbackUrl);
        stringRedisTemplate.opsForValue().set(OAUTH_STATE_PREFIX + state, statePayload.toString(), OAUTH_STATE_TTL);

        String authorizeUrl = "https://github.com/login/oauth/authorize"
                + "?client_id=" + urlEncode(clientId.trim())
                + "&redirect_uri=" + urlEncode(callbackUrl)
                + "&scope=read:user"
                + "&state=" + urlEncode(state);

        GithubAuthorizeVO vo = new GithubAuthorizeVO();
        vo.setAuthorizeUrl(authorizeUrl);
        return vo;
    }

    public void assertValidBindingForAdvancedDomain(Long userId) {
        if (!isGithubVerifyEnabled()) {
            return;
        }
        UserGithubBinding binding = findByUserId(userId);
        if (binding == null) {
            throw new BusinessException(400, "高级域名注册需要先绑定 GitHub 账号");
        }
        String invalidReason = resolveBindingInvalidReason(binding);
        if (invalidReason != null) {
            throw new BusinessException(400, invalidReason);
        }
    }

    public String handleCallback(String code, String state) {
        String frontendBase = resolveFrontendRedirectBase();
        if (!StringUtils.hasText(code) || !StringUtils.hasText(state)) {
            return frontendBase + "?applyMode=advanced&github=error&message=" + urlEncode("授权参数缺失");
        }

        String stateRaw = stringRedisTemplate.opsForValue().get(OAUTH_STATE_PREFIX + state);
        stringRedisTemplate.delete(OAUTH_STATE_PREFIX + state);
        if (!StringUtils.hasText(stateRaw)) {
            return frontendBase + "?applyMode=advanced&github=error&message=" + urlEncode("授权状态已失效，请重新发起绑定");
        }

        Long userId;
        String redirectUri;
        try {
            JSONObject statePayload = JSONUtil.parseObj(stateRaw);
            userId = statePayload.getLong("userId");
            redirectUri = statePayload.getStr("redirectUri");
            if (userId == null) {
                userId = Long.parseLong(stateRaw);
                redirectUri = resolveCallbackUrl();
            }
        } catch (Exception ex) {
            userId = Long.parseLong(stateRaw);
            redirectUri = resolveCallbackUrl();
        }

        if (!StringUtils.hasText(redirectUri)) {
            redirectUri = resolveCallbackUrl();
        }

        try {
            JSONObject profile = exchangeCodeAndFetchProfile(code, redirectUri);
            bindGithubAccount(userId, profile);
            githubBindingCacheService.evictUserStatus(userId);
            return frontendBase + "?applyMode=advanced&github=success";
        } catch (BusinessException ex) {
            return frontendBase + "?applyMode=advanced&github=error&message=" + urlEncode(ex.getMessage());
        } catch (Exception ex) {
            log.error("GitHub binding callback failed for user {}", userId, ex);
            return frontendBase + "?applyMode=advanced&github=error&message=" + urlEncode("GitHub 绑定失败，请稍后重试");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    protected void bindGithubAccount(Long userId, JSONObject profile) {
        Long githubId = profile.getLong("id");
        if (githubId == null) {
            throw new BusinessException(400, "无法获取 GitHub 账号信息");
        }

        assertGithubProfileEligible(profile);

        LocalDateTime githubCreatedAt = parseGithubCreatedAt(profile.getStr("created_at"));
        if (!isAccountAgeValid(githubCreatedAt)) {
            throw new BusinessException(400, "GitHub 账号注册时间不符合要求（需注册满 "
                    + getMinAccountYears() + " 年）");
        }

        UserGithubBinding existingByGithub = findByGithubId(githubId);
        if (existingByGithub != null && !existingByGithub.getUserId().equals(userId)) {
            throw new BusinessException(400, "该 GitHub 账号已被其他站内账号绑定");
        }

        UserGithubBinding existingByUser = findByUserId(userId);
        if (existingByUser != null && !existingByUser.getGithubId().equals(githubId)) {
            throw new BusinessException(400, "当前账号已绑定其他 GitHub 账号，如需更换请联系管理员");
        }

        UserGithubBinding binding = existingByUser != null ? existingByUser : new UserGithubBinding();
        binding.setUserId(userId);
        binding.setGithubId(githubId);
        binding.setGithubLogin(profile.getStr("login"));
        binding.setGithubName(profile.getStr("name"));
        binding.setGithubEmail(profile.getStr("email"));
        binding.setGithubAvatarUrl(profile.getStr("avatar_url"));
        binding.setGithubProfileUrl(profile.getStr("html_url"));
        binding.setGithubBio(profile.getStr("bio"));
        binding.setGithubCompany(profile.getStr("company"));
        binding.setGithubLocation(profile.getStr("location"));
        binding.setGithubBlog(profile.getStr("blog"));
        binding.setGithubNodeId(profile.getStr("node_id"));
        binding.setGithubType(profile.getStr("type"));
        binding.setGithubPublicRepos(profile.getInt("public_repos"));
        binding.setGithubFollowers(profile.getInt("followers"));
        binding.setGithubFollowing(profile.getInt("following"));
        binding.setGithubCreatedAt(githubCreatedAt);
        binding.setRawProfileJson(profile.toString());
        binding.setBoundAt(LocalDateTime.now());

        if (existingByUser == null) {
            userGithubBindingMapper.insert(binding);
        } else {
            userGithubBindingMapper.updateById(binding);
        }
    }

    private JSONObject exchangeCodeAndFetchProfile(String code, String redirectUri) throws Exception {
        String clientId = systemConfigService.getConfigValue("advanced_domain_github_client_id");
        String clientSecret = systemConfigService.getConfigValue("advanced_domain_github_client_secret");
        if (!StringUtils.hasText(clientId) || !StringUtils.hasText(clientSecret)) {
            throw new BusinessException(500, "GitHub OAuth 未完整配置");
        }

        String accessToken;
        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpPost tokenRequest = new HttpPost("https://github.com/login/oauth/access_token");
            tokenRequest.setHeader(HttpHeaders.ACCEPT, "application/json");
            tokenRequest.setEntity(new UrlEncodedFormEntity(List.of(
                    new BasicNameValuePair("client_id", clientId.trim()),
                    new BasicNameValuePair("client_secret", clientSecret.trim()),
                    new BasicNameValuePair("code", code),
                    new BasicNameValuePair("redirect_uri", redirectUri)
            ), StandardCharsets.UTF_8));

            String tokenBody = httpClient.execute(tokenRequest, response ->
                    EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8));
            JSONObject tokenJson = JSONUtil.parseObj(tokenBody);
            if (tokenJson.containsKey("error")) {
                throw new BusinessException(400, "GitHub 授权失败：" + tokenJson.getStr("error_description", tokenJson.getStr("error")));
            }
            accessToken = tokenJson.getStr("access_token");
            if (!StringUtils.hasText(accessToken)) {
                throw new BusinessException(400, "GitHub 授权失败，未获取到 access token");
            }

            HttpGet userRequest = new HttpGet("https://api.github.com/user");
            userRequest.setHeader(HttpHeaders.ACCEPT, "application/vnd.github+json");
            userRequest.setHeader(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
            userRequest.setHeader("X-GitHub-Api-Version", "2022-11-28");
            return httpClient.execute(userRequest, response -> {
                int status = response.getCode();
                String userBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                if (status == 403 && containsSuspendedHint(userBody)) {
                    throw new BusinessException(400, "该 GitHub 账号已被封禁或暂停，无法用于高级域名注册");
                }
                if (status < 200 || status >= 300) {
                    throw new BusinessException(400, "获取 GitHub 账号信息失败，请稍后重试");
                }
                return JSONUtil.parseObj(userBody);
            });
        }
    }

    private UserGithubBinding findByUserId(Long userId) {
        return userGithubBindingMapper.selectOne(new LambdaQueryWrapper<UserGithubBinding>()
                .eq(UserGithubBinding::getUserId, userId));
    }

    private UserGithubBinding findByGithubId(Long githubId) {
        return userGithubBindingMapper.selectOne(new LambdaQueryWrapper<UserGithubBinding>()
                .eq(UserGithubBinding::getGithubId, githubId));
    }

    private boolean isAccountAgeValid(LocalDateTime githubCreatedAt) {
        if (githubCreatedAt == null) {
            return false;
        }
        return !githubCreatedAt.isAfter(getRequiredCreatedBefore());
    }

    /**
     * 校验绑定是否满足高级域名要求；返回 null 表示有效，否则为失败原因。
     * 仅允许状态正常的个人（User）与组织（Organization），禁止 Bot 与封禁/暂停账号。
     */
    private String resolveBindingInvalidReason(UserGithubBinding binding) {
        if (!isAccountAgeValid(binding.getGithubCreatedAt())) {
            return "绑定的 GitHub 账号注册时间不符合要求";
        }
        return resolveAccountEligibilityReason(
                binding.getGithubType(),
                binding.getGithubLogin(),
                extractSuspendedAt(binding.getRawProfileJson())
        );
    }

    private void assertGithubProfileEligible(JSONObject profile) {
        String reason = resolveAccountEligibilityReason(
                profile.getStr("type"),
                profile.getStr("login"),
                profile.getStr("suspended_at")
        );
        if (reason != null) {
            throw new BusinessException(400, reason);
        }
    }

    private String resolveAccountEligibilityReason(String type, String login, String suspendedAt) {
        if (StringUtils.hasText(suspendedAt)) {
            return "该 GitHub 账号已被封禁或暂停，无法用于高级域名注册";
        }
        if (isBotAccount(type, login)) {
            return "不支持绑定 Bot 账号，请使用状态正常的个人或组织账号";
        }
        if (!isAllowedGithubAccountType(type)) {
            return "仅支持状态正常的个人或组织 GitHub 账号";
        }
        return null;
    }

    private boolean isAllowedGithubAccountType(String type) {
        if (!StringUtils.hasText(type)) {
            return false;
        }
        return "User".equalsIgnoreCase(type.trim()) || "Organization".equalsIgnoreCase(type.trim());
    }

    private boolean isBotAccount(String type, String login) {
        if (StringUtils.hasText(type) && "Bot".equalsIgnoreCase(type.trim())) {
            return true;
        }
        return StringUtils.hasText(login) && login.trim().toLowerCase().endsWith("[bot]");
    }

    private String extractSuspendedAt(String rawProfileJson) {
        if (!StringUtils.hasText(rawProfileJson)) {
            return null;
        }
        try {
            return JSONUtil.parseObj(rawProfileJson).getStr("suspended_at");
        } catch (Exception ex) {
            log.warn("Failed to parse GitHub raw profile json for suspended_at", ex);
            return null;
        }
    }

    private boolean containsSuspendedHint(String body) {
        if (!StringUtils.hasText(body)) {
            return false;
        }
        String lower = body.toLowerCase();
        return lower.contains("suspend") || lower.contains("banned") || lower.contains("disabled");
    }

    private LocalDateTime parseGithubCreatedAt(String createdAt) {
        if (!StringUtils.hasText(createdAt)) {
            return null;
        }
        return OffsetDateTime.parse(createdAt).toLocalDateTime();
    }

    private void fillBindingInfo(GithubBindingStatusVO vo, UserGithubBinding binding) {
        vo.setGithubLogin(binding.getGithubLogin());
        vo.setGithubName(binding.getGithubName());
        vo.setGithubAvatarUrl(binding.getGithubAvatarUrl());
        vo.setGithubProfileUrl(binding.getGithubProfileUrl());
        vo.setGithubCreatedAt(binding.getGithubCreatedAt());
        vo.setBoundAt(binding.getBoundAt());
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
