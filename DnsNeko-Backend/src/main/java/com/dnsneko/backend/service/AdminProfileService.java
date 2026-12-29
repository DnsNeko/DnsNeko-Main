package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.dto.AdminChangeEmailRequest;
import com.dnsneko.backend.dto.AdminChangePasswordRequest;
import com.dnsneko.backend.dto.TwoFactorDisableRequest;
import com.dnsneko.backend.dto.TwoFactorEnableRequest;
import com.dnsneko.backend.entity.Admin;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.AdminMapper;
import com.dnsneko.backend.vo.AdminProfileVO;
import com.dnsneko.backend.vo.TwoFactorSetupVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
@RequiredArgsConstructor
public class AdminProfileService {

    private final AdminMapper adminMapper;
    private final LoginVerificationService loginVerificationService;
    private final RegisterVerificationService registerVerificationService;
    private final TwoFactorService twoFactorService;
    private final AdminSessionService adminSessionService;
    private final PasswordEncoder passwordEncoder;

    public AdminProfileVO getProfile(Long adminId) {
        Admin admin = getExistingAdmin(adminId);
        AdminProfileVO vo = new AdminProfileVO();
        vo.setId(admin.getId());
        vo.setUsername(admin.getUsername());
        vo.setEmail(admin.getEmail());
        vo.setRole(admin.getRole());
        vo.setStatus(admin.getStatus());
        vo.setTwoFactorEnabled(admin.getTwoFactorEnabled());
        vo.setLastLoginTime(admin.getLastLoginTime());
        vo.setLastLoginIp(admin.getLastLoginIp());
        vo.setCreatedAt(admin.getCreatedAt());
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeUsername(Long adminId, String username) {
        Admin admin = getExistingAdmin(adminId);
        String normalizedUsername = normalizeText(username);
        if (!StringUtils.hasText(normalizedUsername)) {
            throw BusinessException.keyed(400, "admin.username_empty");
        }
        if (normalizedUsername.equals(admin.getUsername())) {
            return;
        }
        LambdaQueryWrapper<Admin> query = new LambdaQueryWrapper<>();
        query.eq(Admin::getUsername, normalizedUsername).ne(Admin::getId, adminId);
        if (adminMapper.selectCount(query) > 0) {
            throw BusinessException.keyed(400, "auth.username_exists");
        }
        admin.setUsername(normalizedUsername);
        adminMapper.updateById(admin);
    }

    public void sendChangePasswordCode(Long adminId, String clientIp) {
        Admin admin = getExistingAdmin(adminId);
        loginVerificationService.sendCode(
                toAdminLikeUser(admin),
                clientIp,
                "后台密码修改验证码",
                "您正在修改后台管理员密码，本次验证码为 <strong>%s</strong>，10分钟内有效。若非本人操作，请立即检查账号安全。",
                "mail.admin_password_change_unavailable"
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long adminId, AdminChangePasswordRequest request) {
        Admin admin = getExistingAdmin(adminId);
        if (!request.getEmailCode().trim().matches("\\d{6}")) {
            throw BusinessException.keyed(400, "profile.email_code_format");
        }
        loginVerificationService.verifyCode(admin.getEmail(), request.getEmailCode().trim());
        admin.setPassword(passwordEncoder.encode(request.getNewPassword()));
        adminMapper.updateById(admin);
        adminSessionService.rotateTokenVersion(adminId);
        loginVerificationService.consumeCode(admin.getEmail());
    }

    public void sendCurrentEmailChangeCode(Long adminId, String clientIp) {
        Admin admin = getExistingAdmin(adminId);
        loginVerificationService.sendCode(
                toAdminLikeUser(admin),
                clientIp,
                "后台邮箱修改验证码",
                "您正在修改后台管理员邮箱，当前邮箱验证码为 <strong>%s</strong>，10分钟内有效。若非本人操作，请立即检查账号安全。",
                "mail.admin_email_change_unavailable"
        );
    }

    public void sendNewEmailChangeCode(Long adminId, String newEmail, String clientIp) {
        Admin admin = getExistingAdmin(adminId);
        String normalizedNewEmail = normalizeEmail(newEmail);
        validateNewEmail(admin, normalizedNewEmail);
        registerVerificationService.sendCode(
                normalizedNewEmail,
                clientIp,
                "后台邮箱修改验证码",
                "您正在修改后台管理员邮箱，新邮箱验证码为 <strong>%s</strong>，10分钟内有效。若非本人操作，请勿继续。",
                "mail.admin_email_change_unavailable"
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeEmail(Long adminId, AdminChangeEmailRequest request) {
        Admin admin = getExistingAdmin(adminId);
        String newEmail = normalizeEmail(request.getNewEmail());
        validateNewEmail(admin, newEmail);
        registerVerificationService.verifyCode(newEmail, request.getNewEmailCode().trim());
        admin.setEmail(newEmail);
        adminMapper.updateById(admin);
        registerVerificationService.consumeCode(newEmail);
    }

    @Transactional(rollbackFor = Exception.class)
    public TwoFactorSetupVO setupTwoFactor(Long adminId) {
        return twoFactorService.setupAdminTwoFactor(adminId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void enableTwoFactor(Long adminId, TwoFactorEnableRequest request) {
        twoFactorService.enableAdminTwoFactor(adminId, request.getCode());
    }

    public void sendDisableTwoFactorCode(Long adminId, String clientIp) {
        twoFactorService.sendDisableAdminTwoFactorCode(adminId, clientIp);
    }

    @Transactional(rollbackFor = Exception.class)
    public void disableTwoFactor(Long adminId, TwoFactorDisableRequest request) {
        twoFactorService.disableAdminTwoFactor(adminId, request.getEmailCode(), request.getOtpCode());
    }

    private Admin getExistingAdmin(Long adminId) {
        Admin admin = adminMapper.selectById(adminId);
        if (admin == null) {
            throw BusinessException.keyed(404, "admin.not_found");
        }
        return admin;
    }

    private void validateNewEmail(Admin admin, String newEmail) {
        if (!StringUtils.hasText(newEmail)) {
            throw BusinessException.keyed(400, "profile.new_email_empty");
        }
        if (newEmail.equalsIgnoreCase(normalizeEmail(admin.getEmail()))) {
            throw BusinessException.keyed(400, "profile.new_email_same");
        }
        LambdaQueryWrapper<Admin> query = new LambdaQueryWrapper<>();
        query.eq(Admin::getEmail, newEmail).ne(Admin::getId, admin.getId());
        if (adminMapper.selectCount(query) > 0) {
            throw BusinessException.keyed(400, "admin.email_taken");
        }
    }

    private com.dnsneko.backend.entity.User toAdminLikeUser(Admin admin) {
        com.dnsneko.backend.entity.User user = new com.dnsneko.backend.entity.User();
        user.setEmail(admin.getEmail());
        return user;
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private String normalizeText(String value) {
        return value == null ? "" : value.trim();
    }
}
