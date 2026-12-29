package com.dnsneko.backend.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.dto.LoginEmailCodeRequest;
import com.dnsneko.backend.dto.LoginRequest;
import com.dnsneko.backend.dto.RegisterRequest;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.util.JwtUtil;
import com.dnsneko.backend.vo.LoginResponse;
import com.dnsneko.backend.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 认证服务类
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final DateTimeFormatter REGISTER_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String ERROR_USER_FROZEN = "USER_FROZEN";
    private static final String ERROR_USER_BANNED = "USER_BANNED";
    private static final String ERROR_LOGIN_CREDENTIAL_INVALID = "AUTH_LOGIN_CREDENTIAL_INVALID";
    private static final Pattern PASSWORD_COMPLEXITY_PATTERN = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).+$");

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final SystemConfigService systemConfigService;
    private final UserLoginAsyncService userLoginAsyncService;
    private final NotificationService notificationService;
    private final UserDashboardCacheService userDashboardCacheService;
    private final RegisterVerificationService registerVerificationService;
    private final LoginVerificationService loginVerificationService;
    private final TwoFactorService twoFactorService;
    private final AdminMailNotificationService adminMailNotificationService;
    private final UserSessionService userSessionService;
    private final SecurityThrottleService securityThrottleService;
    private final PasswordEncoder passwordEncoder;
    private final InviteService inviteService;

    /**
     * 用户注册
     */
    @Transactional(rollbackFor = Exception.class)
    public LoginResponse register(RegisterRequest request, String clientIp, String userAgent) {
        validateRegisterAvailability();

        String normalizedUsername = request.getUsername().trim();
        String normalizedEmail = normalizeEmail(request.getEmail());

        validateUsername(normalizedUsername);
        validateEmail(normalizedEmail);
        validatePasswordComplexity(request.getPassword());
        registerVerificationService.verifyCode(normalizedEmail, request.getEmailCode());

        ensureUsernameAvailable(normalizedUsername);
        ensureEmailAvailable(normalizedEmail);

        User inviter = inviteService.resolveInviterForRegister(request.getInviteCode());

        // 创建用户
        User user = new User();
        user.setUid(generateUid());
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setStatus(0);
        user.setTwoFactorEnabled(0);
        user.setRegisterIp(clientIp);
        user.setDomainLimit(systemConfigService.getIntConfigValue("max_domains_per_user", 50));
        user.setRegisterTime(LocalDateTime.now());
        user.setDeleted(0);
        user.setAvatar("default.webp");

        userMapper.insert(user);
        registerVerificationService.consumeCode(normalizedEmail);

        if (inviter != null) {
            inviteService.processInviteReward(inviter, user);
            user = userMapper.selectById(user.getId());
        }

        adminMailNotificationService.notifyByTemplate(
                "admin_user_register_notice_mail",
                Map.of(
                        "username", user.getUsername(),
                        "email", user.getEmail(),
                        "registerIp", clientIp,
                        "registerTime", user.getRegisterTime().format(REGISTER_TIME_FORMATTER),
                        "userAgent", StringUtils.hasText(userAgent) ? userAgent : "未知"
                ),
                "admin_user_register_notice"
        );

        notificationService.notifyUserByTemplate(user.getId(), "register_success", "register_success");

        LocalDateTime loginTime = LocalDateTime.now();
        user.setLastLoginTime(loginTime);
        user.setLastLoginIp(clientIp);
        userMapper.updateById(user);
        userLoginAsyncService.handleLoginSuccess(user.getId(), user.getUsername(), clientIp, userAgent, "密码", loginTime);

        userDashboardCacheService.evictUserDashboard(user.getId());

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), "user");
        userSessionService.createSession(token, user.getId());
        securityThrottleService.clearLoginFailures(user.getUsername());
        securityThrottleService.clearLoginFailures(user.getEmail());

        UserVO userVO = BeanUtil.copyProperties(user, UserVO.class);
        userVO.setRole("user");

        return new LoginResponse(token, userVO);
    }

    public void sendRegisterEmailCode(String username, String email, String clientIp) {
        validateRegisterAvailability();
        String normalizedUsername = normalizeUsername(username);
        String normalizedEmail = normalizeEmail(email);
        validateUsername(normalizedUsername);
        validateEmail(normalizedEmail);

        ensureEmailAvailable(normalizedEmail);
        registerVerificationService.sendRegisterCode(normalizedUsername, normalizedEmail, clientIp);
    }

    /**
     * 校验注册邮箱验证码，不消耗验证码。注册提交时仍会再次校验并消耗。
     */
    public void verifyRegisterEmailCode(String username, String email, String emailCode) {
        validateRegisterAvailability();
        String normalizedUsername = normalizeUsername(username);
        String normalizedEmail = normalizeEmail(email);
        validateUsername(normalizedUsername);
        validateEmail(normalizedEmail);
        ensureUsernameAvailable(normalizedUsername);
        ensureEmailAvailable(normalizedEmail);
        registerVerificationService.ensureVerifyAttemptAllowed(normalizedEmail);
        registerVerificationService.verifyCode(normalizedEmail, emailCode == null ? "" : emailCode.trim());
    }

    public void sendLoginEmailCode(LoginEmailCodeRequest request, String clientIp, String userAgent) {
        User user = getLoginUser(request.getAccount(), true, false);
        validateUserStatus(user, clientIp, userAgent);
        loginVerificationService.sendLoginCode(user, clientIp);
    }

    /**
     * 用户登录
     */
    public LoginResponse login(LoginRequest request, String clientIp, String userAgent) {
        securityThrottleService.ensureLoginIpAllowed(clientIp);
        securityThrottleService.ensureLoginNotLocked(request.getAccount());
        User user = getLoginUser(request.getAccount(), false, isLoginVerificationEnabled());
        String loginMethod;
        if (StringUtils.hasText(request.getOtpCode()) || StringUtils.hasText(request.getEmailCode())) {
            loginMethod = validateLoginSecondFactor(user, request);
        } else {
            if (isLoginVerificationEnabled()) {
                throw BusinessException.keyed(403, "auth.password_login_disabled");
            }
            validatePassword(user, request.getPassword(), clientIp, userAgent);
            loginMethod = "密码";
        }
        validateUserStatus(user, clientIp, userAgent);
        LocalDateTime loginTime = LocalDateTime.now();

        user.setLastLoginTime(loginTime);
        user.setLastLoginIp(clientIp);
        userMapper.updateById(user);

        userLoginAsyncService.handleLoginSuccess(user.getId(), user.getUsername(), clientIp, userAgent, loginMethod, loginTime);

        userDashboardCacheService.evictUserDashboard(user.getId());

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), "user");
        userSessionService.createSession(token, user.getId());
        securityThrottleService.clearLoginFailures(user.getUsername());
        securityThrottleService.clearLoginFailures(user.getEmail());

        UserVO userVO = BeanUtil.copyProperties(user, UserVO.class);
        userVO.setRole("user");

        return new LoginResponse(token, userVO);
    }

    public void logout(String token) {
        userSessionService.invalidateSession(token);
    }

    private User getLoginUser(String account, boolean explicitNotFoundMessage, boolean verificationLoginMode) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.and(wrapper -> wrapper
                .eq(User::getUsername, account)
                .or()
                .eq(User::getEmail, account)
        );
        User user = userMapper.selectOne(queryWrapper);
        if (user == null) {
            if (explicitNotFoundMessage) {
                throw BusinessException.keyed(404, "auth.account_not_found");
            }
            securityThrottleService.recordLoginFailure(account);
            if (verificationLoginMode) {
                throw BusinessException.ofKey(401, ERROR_LOGIN_CREDENTIAL_INVALID, "AUTH_LOGIN_CREDENTIAL_INVALID_CODE");
            }
            throw BusinessException.of(401, ERROR_LOGIN_CREDENTIAL_INVALID);
        }
        return user;
    }

    private void validatePassword(User user, String password, String clientIp, String userAgent) {
        if (!StringUtils.hasText(password) || !passwordEncoder.matches(password, user.getPassword())) {
            securityThrottleService.recordLoginFailure(user.getUsername());
            securityThrottleService.recordLoginFailure(user.getEmail());
            throw BusinessException.of(401, ERROR_LOGIN_CREDENTIAL_INVALID);
        }
    }

    private void validateUserStatus(User user, String clientIp, String userAgent) {
        if (user.getStatus() == 1) {
            if (StringUtils.hasText(user.getBanReason())) {
                throw BusinessException.ofKey(403, ERROR_USER_FROZEN, "USER_FROZEN_WITH_REASON", user.getBanReason());
            }
            throw BusinessException.of(403, ERROR_USER_FROZEN);
        }

        if (user.getStatus() == 2) {
            if (StringUtils.hasText(user.getBanReason())) {
                throw BusinessException.ofKey(403, ERROR_USER_BANNED, "USER_BANNED_WITH_REASON", user.getBanReason());
            }
            throw BusinessException.of(403, ERROR_USER_BANNED);
        }
    }

    private String validateLoginSecondFactor(User user, LoginRequest request) {
        String otpCode = request.getOtpCode();
        if (StringUtils.hasText(otpCode) && canUseOtpLogin(user)) {
            try {
                twoFactorService.verifyCode(user.getTwoFactorSecret(), otpCode.trim());
                return "OTP代码";
            } catch (BusinessException ex) {
                securityThrottleService.recordLoginFailure(user.getUsername());
                securityThrottleService.recordLoginFailure(user.getEmail());
                throw BusinessException.ofKey(401, ERROR_LOGIN_CREDENTIAL_INVALID, "AUTH_LOGIN_CREDENTIAL_INVALID_CODE");
            }
        }

        if (!StringUtils.hasText(request.getEmailCode())) {
            securityThrottleService.recordLoginFailure(user.getUsername());
            securityThrottleService.recordLoginFailure(user.getEmail());
            throw BusinessException.ofKey(401, ERROR_LOGIN_CREDENTIAL_INVALID, "AUTH_LOGIN_CREDENTIAL_INVALID_CODE");
        }
        try {
            loginVerificationService.verifyCode(user.getEmail(), request.getEmailCode().trim());
            loginVerificationService.consumeCode(user.getEmail());
            return "邮箱验证码";
        } catch (BusinessException ex) {
            securityThrottleService.recordLoginFailure(user.getUsername());
            securityThrottleService.recordLoginFailure(user.getEmail());
            throw BusinessException.ofKey(401, ERROR_LOGIN_CREDENTIAL_INVALID, "AUTH_LOGIN_CREDENTIAL_INVALID_CODE");
        }
    }

    private boolean isLoginEmailVerificationRequired(User user) {
        return true;
    }

    private boolean canUseOtpLogin(User user) {
        return Boolean.TRUE.equals(twoFactorService.isUserTwoFactorAvailable())
                && user.getTwoFactorEnabled() != null
                && user.getTwoFactorEnabled() == 1
                && StringUtils.hasText(user.getTwoFactorSecret());
    }

    private boolean isLoginVerificationEnabled() {
        return Boolean.parseBoolean(systemConfigService.getConfigValue("login_verification_enabled"));
    }

    /**
     * 生成唯一UID
     */
    private String generateUid() {
        String uid;
        LambdaQueryWrapper<User> query;
        do {
            uid = RandomUtil.randomString(10).toUpperCase();
            query = new LambdaQueryWrapper<>();
            query.eq(User::getUid, uid);
        } while (userMapper.selectCount(query) > 0);

        return uid;
    }

    private void ensureUsernameAvailable(String username) {
        LambdaQueryWrapper<User> usernameQuery = new LambdaQueryWrapper<>();
        usernameQuery.eq(User::getUsername, username);
        if (userMapper.selectCount(usernameQuery) > 0) {
            throw BusinessException.keyed(400, "auth.username_exists");
        }
    }

    private void ensureEmailAvailable(String email) {
        LambdaQueryWrapper<User> emailQuery = new LambdaQueryWrapper<>();
        emailQuery.eq(User::getEmail, email);
        if (userMapper.selectCount(emailQuery) > 0) {
            throw BusinessException.keyed(400, "auth.email_registered");
        }
    }

    private void validateRegisterAvailability() {
        String allowRegister = systemConfigService.getConfigValue("allow_register");
        if ("false".equalsIgnoreCase(allowRegister)) {
            throw BusinessException.keyed(403, "auth.register_disabled");
        }
    }

    private void validateUsername(String username) {
        List<String> blockedWords = splitConfigValues(systemConfigService.getConfigValue("username_blocked_words"));
        String lowerUsername = username.toLowerCase(Locale.ROOT);
        for (String blockedWord : blockedWords) {
            if (lowerUsername.contains(blockedWord.toLowerCase(Locale.ROOT))) {
                throw BusinessException.keyed(400, "auth.username_blocked");
            }
        }
    }

    private void validateEmail(String email) {
        validateRegisterEmailBlacklist(email);
        validateRegisterEmailRestrictedPattern(email);

        String allowAllEmailRegister = systemConfigService.getConfigValue("allow_all_email_register");
        if ("true".equalsIgnoreCase(allowAllEmailRegister)) {
            return;
        }
        List<String> allowedSuffixes = splitConfigValues(systemConfigService.getConfigValue("allowed_email_suffixes"));
        if (allowedSuffixes.isEmpty()) {
            throw BusinessException.keyed(400, "auth.email_suffix_not_configured");
        }
        String lowerEmail = email.toLowerCase(Locale.ROOT);
        boolean matched = allowedSuffixes.stream()
                .map(item -> item.startsWith("@") ? item.toLowerCase(Locale.ROOT) : ("@" + item).toLowerCase(Locale.ROOT))
                .anyMatch(lowerEmail::endsWith);
        if (!matched) {
            throw BusinessException.keyed(400, "auth.email_suffix_unsupported");
        }
    }

    private void validateRegisterEmailRestrictedPattern(String email) {
        int atIndex = email.indexOf('@');
        if (atIndex <= 0) {
            return;
        }
        String localPart = email.substring(0, atIndex);
        if (localPart.indexOf('+') >= 0) {
            throw BusinessException.keyed(400, "auth.email_temporarily_unavailable");
        }
        long dotCount = localPart.chars().filter(ch -> ch == '.').count();
        if (dotCount >= 2) {
            throw BusinessException.keyed(400, "auth.email_temporarily_unavailable");
        }
    }

    private void validateRegisterEmailBlacklist(String email) {
        List<String> entries = splitConfigValues(systemConfigService.getConfigValue("register_email_blacklist"));
        if (entries.isEmpty()) {
            return;
        }
        String lowerEmail = email.toLowerCase(Locale.ROOT);
        for (String entry : entries) {
            String blockedEmail;
            String reason = null;
            int colonIndex = entry.indexOf(':');
            if (colonIndex >= 0) {
                blockedEmail = entry.substring(0, colonIndex).trim();
                String reasonPart = entry.substring(colonIndex + 1).trim();
                if (StringUtils.hasText(reasonPart)) {
                    reason = reasonPart;
                }
            } else {
                blockedEmail = entry.trim();
            }
            if (!StringUtils.hasText(blockedEmail)) {
                continue;
            }
            if (lowerEmail.equals(blockedEmail.toLowerCase(Locale.ROOT))) {
                if (StringUtils.hasText(reason)) {
                    throw BusinessException.keyed(400, "auth.email_blocked_with_reason", reason);
                }
                throw BusinessException.keyed(400, "auth.email_blocked");
            }
        }
    }

    private List<String> splitConfigValues(String rawValue) {
        if (!StringUtils.hasText(rawValue)) {
            return List.of();
        }
        return Arrays.stream(rawValue.split("[,\n\r]+"))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
    }

    private void validatePasswordComplexity(String password) {
        if (!StringUtils.hasText(password)) {
            throw BusinessException.keyed(400, "auth.password_empty");
        }
        String trimmed = password.trim();
        if (trimmed.length() < 8 || trimmed.length() > 32) {
            throw BusinessException.keyed(400, "auth.password_length");
        }
        if (!PASSWORD_COMPLEXITY_PATTERN.matcher(trimmed).matches()) {
            throw BusinessException.keyed(400, "auth.password_complexity");
        }
    }

    private String normalizeUsername(String username) {
        return username == null ? "" : username.trim();
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
