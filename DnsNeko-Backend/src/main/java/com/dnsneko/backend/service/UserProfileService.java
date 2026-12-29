package com.dnsneko.backend.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.dto.ChangeEmailRequest;
import com.dnsneko.backend.dto.ChangePasswordRequest;
import com.dnsneko.backend.dto.TwoFactorDisableRequest;
import com.dnsneko.backend.dto.TwoFactorEnableRequest;
import com.dnsneko.backend.dto.UpdateProfileRequest;
import com.dnsneko.backend.dto.UpdateWhoisContactRequest;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.entity.UserProfile;
import com.dnsneko.backend.entity.UserRestriction;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.mapper.UserProfileMapper;
import com.dnsneko.backend.vo.EmailChangeStatusVO;
import com.dnsneko.backend.vo.TwoFactorSetupVO;
import com.dnsneko.backend.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * 用户个人中心服务类
 */
@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserMapper userMapper;
    private final UserProfileMapper userProfileMapper;
    private final SubdomainMapper subdomainMapper;
    private final NotificationService notificationService;
    private final TwoFactorService twoFactorService;
    private final LoginVerificationService loginVerificationService;
    private final RegisterVerificationService registerVerificationService;
    private final SystemConfigService systemConfigService;
    private final UserRestrictionService userRestrictionService;
    private final PasswordEncoder passwordEncoder;
    private final WhoisCacheService whoisCacheService;
    private static final DateTimeFormatter SECURITY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final java.util.regex.Pattern PASSWORD_COMPLEXITY_PATTERN = java.util.regex.Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).+$");

    /**
     * 获取用户完整资料
     */
    @Cacheable(cacheNames = RedisCacheConfig.USER_PROFILE_CACHE, key = "#userId", unless = "#result == null")
    public UserVO getUserProfile(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.keyed(404, "user.not_found");
        }
        
        UserVO vo = BeanUtil.copyProperties(user, UserVO.class);
        
        // 获取扩展资料
        LambdaQueryWrapper<UserProfile> query = new LambdaQueryWrapper<>();
        query.eq(UserProfile::getUserId, userId);
        UserProfile profile = userProfileMapper.selectOne(query);
        
        if (profile != null) {
            BeanUtil.copyProperties(profile, vo);
        }

        UserRestriction restriction = userRestrictionService.getRestriction(userId);
        if (restriction != null) {
            vo.setRestrictRegisterDomain(restriction.getRestrictRegisterDomain());
            vo.setRestrictTransferDomain(restriction.getRestrictTransferDomain());
            vo.setRestrictSubmitTicket(restriction.getRestrictSubmitTicket());
            int dnsRestricted = (Integer.valueOf(1).equals(restriction.getRestrictModifyDns())
                    || Integer.valueOf(1).equals(restriction.getRestrictAddDeleteDns())) ? 1 : 0;
            vo.setRestrictModifyDns(dnsRestricted);
            vo.setRestrictAddDeleteDns(dnsRestricted);
            vo.setRestrictModifyProfile(restriction.getRestrictModifyProfile());
        }

        if (vo.getMailPushPreference() == null) {
            vo.setMailPushPreference(NotificationPreferenceService.MAIL_PUSH_ALL);
        }

        vo.setDomainCount(subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getUserId, userId)));

        if (user.getRegisterTime() != null) {
            vo.setRegisteredDays(Math.max(0, ChronoUnit.DAYS.between(user.getRegisterTime(), LocalDateTime.now())));
        } else {
            vo.setRegisteredDays(0L);
        }
        
        return vo;
    }

    /**
     * 更新个人资料
     */
    @Transactional(rollbackFor = Exception.class)
    @Caching(evict = {
            @CacheEvict(cacheNames = RedisCacheConfig.USER_PROFILE_CACHE, key = "#userId"),
            @CacheEvict(cacheNames = RedisCacheConfig.USER_MAIL_PREFERENCE_CACHE, key = "#userId")
    })
    public void updateProfile(Long userId, UpdateProfileRequest request) {
        userRestrictionService.assertCanModifyProfile(userId);
        LambdaQueryWrapper<UserProfile> query = new LambdaQueryWrapper<>();
        query.eq(UserProfile::getUserId, userId);
        UserProfile profile = userProfileMapper.selectOne(query);
        
        if (profile == null) {
            profile = new UserProfile();
            profile.setUserId(userId);
            BeanUtil.copyProperties(request, profile);
            userProfileMapper.insert(profile);
        } else {
            BeanUtil.copyProperties(request, profile);
            userProfileMapper.updateById(profile);
        }

        // Update avatar in user table if provided
        if (request.getAvatar() != null) {
            User user = userMapper.selectById(userId);
            if (user != null) {
                user.setAvatar(request.getAvatar());
                userMapper.updateById(user);
            }
        }

        notificationService.notifyUserByTemplate(userId, "profile_updated", "profile_updated");
    }

    /**
     * 更新 Whois 域名联系人
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.USER_PROFILE_CACHE, key = "#userId")
    public void updateWhoisContact(Long userId, UpdateWhoisContactRequest request) {
        userRestrictionService.assertCanModifyProfile(userId);
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.keyed(404, "user.not_found");
        }

        String name = trimToNull(request.getWhoisContactName(), 100);
        String country = trimToNull(request.getWhoisContactCountry(), 100);
        String email = trimToNull(request.getWhoisContactEmail(), 100);
        String links = trimToNull(request.getWhoisContactLinks(), 5000);

        if (StringUtils.hasText(email)) {
            String emailPattern = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";
            if (!email.matches(emailPattern)) {
                throw BusinessException.keyed(400, "profile.contact_email_invalid");
            }
        }

        String hit = findViolationKeyword(name, country, email, links);
        if (hit != null) {
            throw BusinessException.keyed(400, "profile.content_violation", hit);
        }

        Integer whoisPublic = request.getWhoisPublic() != null && request.getWhoisPublic() == 1 ? 1 : 0;
        user.setWhoisPublic(whoisPublic);
        user.setWhoisContactName(name);
        user.setWhoisContactCountry(country);
        user.setWhoisContactEmail(email);
        user.setWhoisContactLinks(links);
        userMapper.updateById(user);
        whoisCacheService.evictAll();
    }

    private String trimToNull(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > maxLength) {
            throw BusinessException.keyed(400, "profile.field_too_long", maxLength);
        }
        return trimmed;
    }

    private String findViolationKeyword(String... values) {
        String keywordsText = systemConfigService.getConfigValue("content_review_keywords");
        if (!StringUtils.hasText(keywordsText)) {
            return null;
        }
        java.util.List<String> keywords = java.util.Arrays.stream(keywordsText.split("[,\\n\\r]+"))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
        if (keywords.isEmpty()) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                builder.append(value).append('\n');
            }
        }
        if (builder.length() == 0) {
            return null;
        }
        String content = builder.toString().toLowerCase();
        for (String keyword : keywords) {
            String k = keyword.toLowerCase();
            if (!k.isEmpty() && content.contains(k)) {
                return keyword;
            }
        }
        return null;
    }

    /**
     * 修改密码
     */
    public void sendChangePasswordCode(Long userId, String clientIp) {
        userRestrictionService.assertCanModifyProfile(userId);
        User user = getExistingUser(userId);
        loginVerificationService.sendCode(
                user,
                clientIp,
                "密码修改验证码",
                "您正在进行登录密码修改操作，本次验证码为 <strong>%s</strong>，10分钟内有效。若非本人操作，请立即检查账号安全。",
                "mail.password_change_unavailable"
        );
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.USER_PROFILE_CACHE, key = "#userId")
    public void changePassword(Long userId, ChangePasswordRequest request) {
        userRestrictionService.assertCanModifyProfile(userId);
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.keyed(404, "user.not_found");
        }
        if (!StringUtils.hasText(request.getEmailCode()) || !request.getEmailCode().trim().matches("\\d{6}")) {
            throw BusinessException.keyed(400, "profile.email_code_format");
        }
        LocalDateTime changedAt = LocalDateTime.now();
        loginVerificationService.verifyCode(user.getEmail(), request.getEmailCode().trim());

        if (!StringUtils.hasText(request.getNewPassword())) {
            throw BusinessException.keyed(400, "profile.new_password_empty");
        }
        String newPassword = request.getNewPassword().trim();
        if (newPassword.length() < 8 || newPassword.length() > 32) {
            throw BusinessException.keyed(400, "auth.password_length");
        }
        if (!PASSWORD_COMPLEXITY_PATTERN.matcher(newPassword).matches()) {
            throw BusinessException.keyed(400, "auth.password_complexity");
        }
        
        user.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);
        loginVerificationService.consumeCode(user.getEmail());
        notificationService.notifyUserByTemplate(
                userId,
                "security_password_changed",
                Map.of("changedAt", changedAt.format(SECURITY_TIME_FORMATTER)),
                "security_settings_changed"
        );
    }

    public EmailChangeStatusVO getEmailChangeStatus(Long userId) {
        User user = getExistingUser(userId);
        int intervalDays = getEmailChangeIntervalDays();
        long remainingDays = calculateRemainingDays(user.getLastEmailChangeTime(), intervalDays);
        return new EmailChangeStatusVO(intervalDays, remainingDays <= 0, Math.max(remainingDays, 0), user.getEmail());
    }

    public void sendCurrentEmailChangeCode(Long userId, String clientIp) {
        userRestrictionService.assertCanModifyProfile(userId);
        User user = getExistingUser(userId);
        ensureEmailChangeAllowed(user);
        loginVerificationService.sendCode(
                user,
                clientIp,
                "邮箱修改验证码",
                "您正在进行登录邮箱修改操作，当前邮箱验证码为 <strong>%s</strong>，10分钟内有效。若非本人操作，请立即检查账号安全。",
                "mail.email_change_unavailable"
        );
    }

    public void sendNewEmailChangeCode(Long userId, String newEmail, String clientIp) {
        userRestrictionService.assertCanModifyProfile(userId);
        User user = getExistingUser(userId);
        ensureEmailChangeAllowed(user);
        String normalizedEmail = normalizeEmail(newEmail);
        validateNewEmail(user, normalizedEmail);
        registerVerificationService.sendCode(
                normalizedEmail,
                clientIp,
                "邮箱修改验证码",
                "您正在进行登录邮箱修改操作，新邮箱验证码为 <strong>%s</strong>，10分钟内有效。若非本人操作，请勿继续。",
                "mail.email_change_unavailable"
        );
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.USER_PROFILE_CACHE, key = "#userId")
    public void changeEmail(Long userId, ChangeEmailRequest request) {
        userRestrictionService.assertCanModifyProfile(userId);
        User user = getExistingUser(userId);
        ensureEmailChangeAllowed(user);

        String currentEmail = normalizeEmail(user.getEmail());
        String normalizedNewEmail = normalizeEmail(request.getNewEmail());
        LocalDateTime changedAt = LocalDateTime.now();
        validateNewEmail(user, normalizedNewEmail);

        loginVerificationService.verifyCode(currentEmail, request.getCurrentEmailCode().trim());
        registerVerificationService.verifyCode(normalizedNewEmail, request.getNewEmailCode().trim());

        user.setEmail(normalizedNewEmail);
        user.setLastEmailChangeTime(changedAt);
        userMapper.updateById(user);

        loginVerificationService.consumeCode(currentEmail);
        registerVerificationService.consumeCode(normalizedNewEmail);
        notificationService.notifyUserByTemplateToEmail(
                userId,
                "security_email_changed",
                Map.of(
                        "oldEmail", currentEmail,
                        "newEmail", normalizedNewEmail,
                        "changedAt", changedAt.format(SECURITY_TIME_FORMATTER)
                ),
                "security_settings_changed",
                currentEmail
        );
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.USER_PROFILE_CACHE, key = "#userId")
    public TwoFactorSetupVO setupTwoFactor(Long userId) {
        userRestrictionService.assertCanModifyProfile(userId);
        return twoFactorService.setupUserTwoFactor(userId);
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.USER_PROFILE_CACHE, key = "#userId")
    public void enableTwoFactor(Long userId, TwoFactorEnableRequest request) {
        userRestrictionService.assertCanModifyProfile(userId);
        twoFactorService.enableUserTwoFactor(userId, request.getCode());
    }

    public void sendDisableTwoFactorCode(Long userId, String clientIp) {
        userRestrictionService.assertCanModifyProfile(userId);
        twoFactorService.sendDisableTwoFactorCode(userId, clientIp);
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.USER_PROFILE_CACHE, key = "#userId")
    public void disableTwoFactor(Long userId, TwoFactorDisableRequest request) {
        userRestrictionService.assertCanModifyProfile(userId);
        twoFactorService.disableUserTwoFactor(userId, request.getEmailCode(), request.getOtpCode());
    }

    private User getExistingUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.keyed(404, "user.not_found");
        }
        return user;
    }

    private void ensureEmailChangeAllowed(User user) {
        long remainingDays = calculateRemainingDays(user.getLastEmailChangeTime(), getEmailChangeIntervalDays());
        if (remainingDays > 0) {
            throw BusinessException.keyed(400, "profile.email_change_wait", remainingDays);
        }
    }

    private int getEmailChangeIntervalDays() {
        return Math.max(systemConfigService.getIntConfigValue("email_change_interval_days", 0), 0);
    }

    private long calculateRemainingDays(LocalDateTime lastEmailChangeTime, int intervalDays) {
        if (intervalDays <= 0 || lastEmailChangeTime == null) {
            return 0;
        }
        LocalDateTime nextAvailableTime = lastEmailChangeTime.plusDays(intervalDays);
        if (!nextAvailableTime.isAfter(LocalDateTime.now())) {
            return 0;
        }
        return Duration.between(LocalDateTime.now(), nextAvailableTime).toDays() + 1;
    }

    private void validateNewEmail(User user, String normalizedEmail) {
        if (!StringUtils.hasText(normalizedEmail)) {
            throw BusinessException.keyed(400, "profile.new_email_empty");
        }
        if (normalizedEmail.equalsIgnoreCase(normalizeEmail(user.getEmail()))) {
            throw BusinessException.keyed(400, "profile.new_email_same");
        }

        LambdaQueryWrapper<User> emailQuery = new LambdaQueryWrapper<>();
        emailQuery.eq(User::getEmail, normalizedEmail);
        emailQuery.ne(User::getId, user.getId());
        if (userMapper.selectCount(emailQuery) > 0) {
            throw BusinessException.keyed(400, "auth.email_registered");
        }

        validateEmailByConfig(normalizedEmail);
    }

    private void validateEmailByConfig(String email) {
        String allowAllEmailRegister = systemConfigService.getConfigValue("allow_all_email_register");
        if ("true".equalsIgnoreCase(allowAllEmailRegister)) {
            return;
        }
        String allowedEmailSuffixes = systemConfigService.getConfigValue("allowed_email_suffixes");
        if (!StringUtils.hasText(allowedEmailSuffixes)) {
            throw BusinessException.keyed(400, "profile.email_suffix_not_configured");
        }
        String lowerEmail = email.toLowerCase();
        boolean matched = java.util.Arrays.stream(allowedEmailSuffixes.split("[,\\n\\r]+"))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .map(item -> item.startsWith("@") ? item.toLowerCase() : ("@" + item).toLowerCase())
                .anyMatch(lowerEmail::endsWith);
        if (!matched) {
            throw BusinessException.keyed(400, "profile.email_suffix_unsupported");
        }
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
