package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.dto.LoginEmailCodeRequest;
import com.dnsneko.backend.dto.LoginRequest;
import com.dnsneko.backend.entity.Admin;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.AdminMapper;
import com.dnsneko.backend.util.JwtUtil;
import com.dnsneko.backend.vo.LoginResponse;
import com.dnsneko.backend.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * 管理员认证服务
 */
@Service
@RequiredArgsConstructor
public class AdminAuthService {

    private static final DateTimeFormatter LOGIN_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String ERROR_LOGIN_CREDENTIAL_INVALID = "AUTH_LOGIN_CREDENTIAL_INVALID";

    private final AdminMapper adminMapper;
    private final JwtUtil jwtUtil;
    private final LoginLogService loginLogService;
    private final LoginVerificationService loginVerificationService;
    private final TwoFactorService twoFactorService;
    private final IpLocationService ipLocationService;
    private final AdminMailNotificationService adminMailNotificationService;
    private final SecurityThrottleService securityThrottleService;
    private final AdminSessionService adminSessionService;
    private final PasswordEncoder passwordEncoder;

    /**
     * 管理员登录
     */
    public LoginResponse login(LoginRequest request, String clientIp, String userAgent) {
        securityThrottleService.ensureLoginIpAllowed(clientIp);
        securityThrottleService.ensureLoginNotLocked(request.getAccount());
        Admin admin = getAdminByAccount(request.getAccount());
        String loginMethod = "密码";

        if (admin == null) {
            securityThrottleService.recordLoginFailure(request.getAccount());
            throw BusinessException.ofKey(401, ERROR_LOGIN_CREDENTIAL_INVALID, "auth.admin_credential_invalid");
        }

        if (admin.getStatus() == 1) {
            throw BusinessException.keyed(403, "auth.admin_disabled");
        }

        loginMethod = validateLoginCredential(admin, request);

        LocalDateTime loginTime = LocalDateTime.now();
        admin.setLastLoginTime(loginTime);
        admin.setLastLoginIp(clientIp);
        adminMapper.updateById(admin);

        loginLogService.recordLogin(admin.getId(), admin.getUsername(), 1, 0, null, clientIp, userAgent);
        adminMailNotificationService.notifyByTemplate(
                "admin_login_success_mail",
                Map.of(
                        "adminUsername", admin.getUsername(),
                        "loginTime", loginTime.format(LOGIN_TIME_FORMATTER),
                        "loginIp", clientIp,
                        "loginLocation", ipLocationService.resolveLocation(clientIp),
                        "loginMethod", loginMethod,
                        "userAgent", StringUtils.hasText(userAgent) ? userAgent : "未知"
                ),
                "admin_login_success"
        );

        securityThrottleService.clearLoginFailures(admin.getUsername());
        securityThrottleService.clearLoginFailures(admin.getEmail());

        Long tokenVersion = adminSessionService.currentTokenVersion(admin.getId());
        String token = jwtUtil.generateToken(admin.getId(), admin.getUsername(), "admin", tokenVersion);
        adminSessionService.createSession(token, admin.getId());

        UserVO userVO = new UserVO();
        userVO.setId(admin.getId());
        userVO.setUsername(admin.getUsername());
        userVO.setEmail(admin.getEmail());
        userVO.setStatus(admin.getStatus());
        userVO.setRole("admin");
        userVO.setTwoFactorEnabled(admin.getTwoFactorEnabled());
        userVO.setLastLoginTime(admin.getLastLoginTime());
        userVO.setLastLoginIp(admin.getLastLoginIp());

        return new LoginResponse(token, userVO);
    }

    public void sendLoginEmailCode(LoginEmailCodeRequest request, String clientIp, String userAgent) {
        Admin admin = getAdminByAccount(request.getAccount());
        if (admin == null) {
            throw BusinessException.keyed(404, "auth.admin_account_not_found");
        }
        if (admin.getStatus() == 1) {
            throw BusinessException.keyed(403, "auth.admin_disabled");
        }
        loginVerificationService.sendCode(
                toUserLikeAdmin(admin),
                clientIp,
                "后台登录验证码",
                "您的后台登录验证码为 <strong>%s</strong>，10分钟内有效。若非本人操作，请立即检查账号安全。",
                "mail.admin_login_code_unavailable"
        );
    }

    private Admin getAdminByAccount(String account) {
        LambdaQueryWrapper<Admin> query = new LambdaQueryWrapper<>();
        query.eq(Admin::getUsername, account)
                .or()
                .eq(Admin::getEmail, account);
        return adminMapper.selectOne(query);
    }

    public void logout(String token) {
        if (StringUtils.hasText(token)) {
            adminSessionService.invalidateSession(token);
        }
    }

    private String validateLoginCredential(Admin admin, LoginRequest request) {
        if (!twoFactorService.isAdminLoginVerificationEnabled()) {
            if (!StringUtils.hasText(request.getPassword()) || !passwordEncoder.matches(request.getPassword(), admin.getPassword())) {
                securityThrottleService.recordLoginFailure(admin.getUsername());
                securityThrottleService.recordLoginFailure(admin.getEmail());
                throw BusinessException.ofKey(401, ERROR_LOGIN_CREDENTIAL_INVALID, "auth.admin_password_invalid");
            }
            return "密码";
        }

        String otpCode = request.getOtpCode();
        if (StringUtils.hasText(otpCode) && canUseOtpLogin(admin)) {
            try {
                twoFactorService.verifyCode(admin.getTwoFactorSecret(), otpCode.trim());
                return "OTP代码";
            } catch (BusinessException ex) {
                securityThrottleService.recordLoginFailure(admin.getUsername());
                securityThrottleService.recordLoginFailure(admin.getEmail());
                throw BusinessException.ofKey(401, ERROR_LOGIN_CREDENTIAL_INVALID, "auth.admin_code_invalid");
            }
        }

        if (!StringUtils.hasText(request.getEmailCode())) {
            securityThrottleService.recordLoginFailure(admin.getUsername());
            securityThrottleService.recordLoginFailure(admin.getEmail());
            throw BusinessException.ofKey(401, ERROR_LOGIN_CREDENTIAL_INVALID, "auth.admin_code_invalid");
        }
        try {
            loginVerificationService.verifyCode(admin.getEmail(), request.getEmailCode().trim());
            loginVerificationService.consumeCode(admin.getEmail());
            return "邮箱验证码";
        } catch (BusinessException ex) {
            securityThrottleService.recordLoginFailure(admin.getUsername());
            securityThrottleService.recordLoginFailure(admin.getEmail());
            throw BusinessException.ofKey(401, ERROR_LOGIN_CREDENTIAL_INVALID, "auth.admin_code_invalid");
        }
    }

    private boolean canUseOtpLogin(Admin admin) {
        return admin.getTwoFactorEnabled() != null
                && admin.getTwoFactorEnabled() == 1
                && StringUtils.hasText(admin.getTwoFactorSecret());
    }

    private User toUserLikeAdmin(Admin admin) {
        User user = new User();
        user.setEmail(admin.getEmail());
        return user;
    }
}
