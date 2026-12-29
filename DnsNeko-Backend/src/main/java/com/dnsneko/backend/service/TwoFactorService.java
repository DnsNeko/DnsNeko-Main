package com.dnsneko.backend.service;

import com.dnsneko.backend.entity.Admin;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.AdminMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.vo.TwoFactorSetupVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class TwoFactorService {

    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int SECRET_BYTES = 20;
    private static final int TIME_STEP_SECONDS = 30;
    private static final DateTimeFormatter SECURITY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final UserMapper userMapper;
    private final AdminMapper adminMapper;
    private final SystemConfigService systemConfigService;
    private final LoginVerificationService loginVerificationService;
    private final NotificationService notificationService;

    public boolean isUserTwoFactorAvailable() {
        return Boolean.parseBoolean(systemConfigService.getConfigValue("allow_user_two_factor"));
    }

    public boolean isAdminLoginVerificationEnabled() {
        return Boolean.parseBoolean(systemConfigService.getConfigValue("admin_login_verification_enabled"));
    }

    @Transactional(rollbackFor = Exception.class)
    public TwoFactorSetupVO setupUserTwoFactor(Long userId) {
        ensureUserTwoFactorAvailable();
        User user = requireUser(userId);
        String secret = generateSecret();
        user.setTwoFactorSecret(secret);
        user.setTwoFactorEnabled(0);
        userMapper.updateById(user);
        return new TwoFactorSetupVO(secret, buildOtpAuthUrl(user.getEmail(), secret));
    }

    @Transactional(rollbackFor = Exception.class)
    public void enableUserTwoFactor(Long userId, String code) {
        ensureUserTwoFactorAvailable();
        User user = requireUser(userId);
        if (!StringUtils.hasText(user.getTwoFactorSecret())) {
            throw BusinessException.keyed(400, "totp.secret_required");
        }
        verifyCode(user.getTwoFactorSecret(), code);
        user.setTwoFactorEnabled(1);
        userMapper.updateById(user);
        notificationService.notifyUserByTemplate(
                userId,
                "security_two_factor_enabled",
                Map.of("changedAt", LocalDateTime.now().format(SECURITY_TIME_FORMATTER)),
                "security_settings_changed"
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public void disableUserTwoFactor(Long userId, String emailCode, String otpCode) {
        User user = requireUser(userId);
        if (user.getTwoFactorEnabled() == null || user.getTwoFactorEnabled() != 1 || !StringUtils.hasText(user.getTwoFactorSecret())) {
            throw BusinessException.keyed(400, "totp.not_enabled");
        }

        if (StringUtils.hasText(otpCode)) {
            verifyCode(user.getTwoFactorSecret(), otpCode.trim());
        } else if (StringUtils.hasText(emailCode)) {
            loginVerificationService.verifyCode(user.getEmail(), emailCode.trim());
            loginVerificationService.consumeCode(user.getEmail());
        } else {
            throw BusinessException.keyed(400, "totp.code_or_email_required");
        }

        user.setTwoFactorEnabled(0);
        user.setTwoFactorSecret(null);
        userMapper.updateById(user);
        notificationService.notifyUserByTemplate(
                userId,
                "security_two_factor_disabled",
                Map.of("changedAt", LocalDateTime.now().format(SECURITY_TIME_FORMATTER)),
                "security_settings_changed"
        );
    }

    public void sendDisableTwoFactorCode(Long userId, String clientIp) {
        User user = requireUser(userId);
        if (user.getTwoFactorEnabled() == null || user.getTwoFactorEnabled() != 1 || !StringUtils.hasText(user.getTwoFactorSecret())) {
            throw BusinessException.keyed(400, "totp.not_enabled");
        }
        loginVerificationService.sendLoginCode(user, clientIp);
    }

    public void verifyCode(String secret, String code) {
        if (!StringUtils.hasText(secret) || !StringUtils.hasText(code) || !code.matches("\\d{6}")) {
            throw BusinessException.keyed(400, "totp.code_invalid");
        }
        long currentStep = Instant.now().getEpochSecond() / TIME_STEP_SECONDS;
        for (long offset = -1; offset <= 1; offset++) {
            if (generateTotp(secret, currentStep + offset).equals(code)) {
                return;
            }
        }
        throw BusinessException.keyed(400, "totp.code_invalid");
    }

    @Transactional(rollbackFor = Exception.class)
    public TwoFactorSetupVO setupAdminTwoFactor(Long adminId) {
        Admin admin = requireAdmin(adminId);
        String secret = generateSecret();
        admin.setTwoFactorSecret(secret);
        admin.setTwoFactorEnabled(0);
        adminMapper.updateById(admin);
        return new TwoFactorSetupVO(secret, buildOtpAuthUrl(admin.getEmail(), secret));
    }

    @Transactional(rollbackFor = Exception.class)
    public void enableAdminTwoFactor(Long adminId, String code) {
        Admin admin = requireAdmin(adminId);
        if (!StringUtils.hasText(admin.getTwoFactorSecret())) {
            throw BusinessException.keyed(400, "totp.secret_required");
        }
        verifyCode(admin.getTwoFactorSecret(), code);
        admin.setTwoFactorEnabled(1);
        adminMapper.updateById(admin);
    }

    public void sendDisableAdminTwoFactorCode(Long adminId, String clientIp) {
        Admin admin = requireAdmin(adminId);
        if (admin.getTwoFactorEnabled() == null || admin.getTwoFactorEnabled() != 1 || !StringUtils.hasText(admin.getTwoFactorSecret())) {
            throw BusinessException.keyed(400, "totp.not_enabled");
        }
        loginVerificationService.sendCode(
                toUserLikeAdmin(admin),
                clientIp,
                "后台TOTP关闭验证码",
                "您正在关闭后台管理员 TOTP 验证，本次验证码为 <strong>%s</strong>，10分钟内有效。若非本人操作，请立即检查账号安全。",
                "mail.admin_totp_disable_unavailable"
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public void disableAdminTwoFactor(Long adminId, String emailCode, String otpCode) {
        Admin admin = requireAdmin(adminId);
        if (admin.getTwoFactorEnabled() == null || admin.getTwoFactorEnabled() != 1 || !StringUtils.hasText(admin.getTwoFactorSecret())) {
            throw BusinessException.keyed(400, "totp.not_enabled");
        }

        if (StringUtils.hasText(otpCode)) {
            verifyCode(admin.getTwoFactorSecret(), otpCode.trim());
        } else if (StringUtils.hasText(emailCode)) {
            loginVerificationService.verifyCode(admin.getEmail(), emailCode.trim());
            loginVerificationService.consumeCode(admin.getEmail());
        } else {
            throw BusinessException.keyed(400, "totp.code_or_email_required");
        }

        admin.setTwoFactorEnabled(0);
        admin.setTwoFactorSecret(null);
        adminMapper.updateById(admin);
    }

    private void ensureUserTwoFactorAvailable() {
        if (!isUserTwoFactorAvailable()) {
            throw BusinessException.keyed(403, "totp.user_disabled");
        }
    }

    private User requireUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.keyed(404, "user.not_found");
        }
        return user;
    }

    private Admin requireAdmin(Long adminId) {
        Admin admin = adminMapper.selectById(adminId);
        if (admin == null) {
            throw BusinessException.keyed(404, "admin.not_found");
        }
        return admin;
    }

    private User toUserLikeAdmin(Admin admin) {
        User user = new User();
        user.setEmail(admin.getEmail());
        return user;
    }

    private String buildOtpAuthUrl(String account, String secret) {
        String issuer = defaultText(systemConfigService.getConfigValue("site_name"), "DnsNeko");
        String label = issuer + ":" + defaultText(account, "user");
        return "otpauth://totp/"
                + urlEncode(label)
                + "?secret=" + secret
                + "&issuer=" + urlEncode(issuer)
                + "&algorithm=SHA1&digits=6&period=30";
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private String defaultText(String value, String fallback) {
        return StringUtils.hasText(value) ? value.trim() : fallback;
    }

    private String generateSecret() {
        byte[] bytes = new byte[SECRET_BYTES];
        new SecureRandom().nextBytes(bytes);
        return base32Encode(bytes);
    }

    private String generateTotp(String secret, long timeStep) {
        try {
            byte[] key = base32Decode(secret);
            byte[] data = ByteBuffer.allocate(8).putLong(timeStep).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);
            int otp = binary % 1_000_000;
            return String.format(Locale.ROOT, "%06d", otp);
        } catch (Exception e) {
            throw BusinessException.keyed(500, "totp.generate_failed");
        }
    }

    private String base32Encode(byte[] bytes) {
        StringBuilder builder = new StringBuilder();
        int index = 0;
        int currByte;
        int digit;
        int nextByte;
        for (int i = 0; i < bytes.length;) {
            currByte = bytes[i] >= 0 ? bytes[i] : bytes[i] + 256;
            if (index > 3) {
                if ((i + 1) < bytes.length) {
                    nextByte = bytes[i + 1] >= 0 ? bytes[i + 1] : bytes[i + 1] + 256;
                } else {
                    nextByte = 0;
                }
                digit = currByte & (0xFF >> index);
                index = (index + 5) % 8;
                digit <<= index;
                digit |= nextByte >> (8 - index);
                i++;
            } else {
                digit = (currByte >> (8 - (index + 5))) & 0x1F;
                index = (index + 5) % 8;
                if (index == 0) {
                    i++;
                }
            }
            builder.append(BASE32_ALPHABET.charAt(digit));
        }
        return builder.toString();
    }

    private byte[] base32Decode(String value) {
        String normalized = value.trim().replace("=", "").replace(" ", "").toUpperCase(Locale.ROOT);
        byte[] bytes = new byte[normalized.length() * 5 / 8];
        int buffer = 0;
        int bitsLeft = 0;
        int index = 0;
        for (char c : normalized.toCharArray()) {
            int val = BASE32_ALPHABET.indexOf(c);
            if (val < 0) {
                continue;
            }
            buffer <<= 5;
            buffer |= val & 0x1F;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                bytes[index++] = (byte) ((buffer >> (bitsLeft - 8)) & 0xFF);
                bitsLeft -= 8;
            }
        }
        if (index == bytes.length) {
            return bytes;
        }
        byte[] result = new byte[index];
        System.arraycopy(bytes, 0, result, 0, index);
        return result;
    }
}
