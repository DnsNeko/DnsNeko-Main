package com.dnsneko.backend.service;

import cn.hutool.core.util.RandomUtil;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class LoginVerificationService {

    private static final int CODE_EXPIRE_MINUTES = 10;
    private static final int SEND_INTERVAL_SECONDS = 60;
    private static final int IP_DAILY_LIMIT = 10;
    private static final String MAIL_ERROR_MESSAGE = "mail.login_code_unavailable";

    private final MailService mailService;

    private final ConcurrentHashMap<String, VerificationCodeEntry> codeStore = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, LocalDateTime> emailSendCooldown = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, LocalDateTime> ipSendCooldown = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, DailySendCounter> ipDailyCounter = new ConcurrentHashMap<>();

    public void sendLoginCode(User user, String clientIp) {
        sendCode(user, clientIp, "登录验证码", "您的登录验证码为 <strong>%s</strong>，10分钟内有效。", MAIL_ERROR_MESSAGE);
    }

    public void sendCode(User user, String clientIp, String mailTitle, String mailContentTemplate, String mailErrorMessage) {
        cleanup();
        ensureMailAvailable();
        ensureSendAllowed(user.getEmail(), clientIp);

        String code = RandomUtil.randomNumbers(6);
        try {
            MailService.MailSendResult result = mailService.sendMail(
                    user.getEmail(),
                    mailTitle,
                    String.format(mailContentTemplate, code),
                    user.getUsername()
            );
            if (!Boolean.TRUE.equals(result.getSuccess()) || !Boolean.TRUE.equals(result.getSent())) {
                throw BusinessException.keyed(500, mailErrorMessage);
            }
        } catch (BusinessException e) {
            throw BusinessException.keyed(500, mailErrorMessage);
        } catch (Exception e) {
            throw BusinessException.keyed(500, mailErrorMessage);
        }

        LocalDateTime now = LocalDateTime.now();
        String normalizedEmail = normalizeEmail(user.getEmail());
        codeStore.put(normalizedEmail, new VerificationCodeEntry(code, now.plusMinutes(CODE_EXPIRE_MINUTES)));
        emailSendCooldown.put(normalizedEmail, now.plusSeconds(SEND_INTERVAL_SECONDS));
        ipSendCooldown.put(clientIp, now.plusSeconds(SEND_INTERVAL_SECONDS));
        ipDailyCounter.compute(clientIp, (key, current) -> {
            LocalDate today = LocalDate.now();
            if (current == null || !today.equals(current.date())) {
                return new DailySendCounter(today, 1);
            }
            return new DailySendCounter(today, current.count() + 1);
        });
    }

    public void verifyCode(String email, String code) {
        cleanup();
        VerificationCodeEntry entry = codeStore.get(normalizeEmail(email));
        if (entry == null || entry.expireAt().isBefore(LocalDateTime.now()) || !entry.code().equals(code)) {
            throw BusinessException.keyed(400, "verify.login_code_invalid");
        }
    }

    public void consumeCode(String email) {
        codeStore.remove(normalizeEmail(email));
    }

    private void ensureMailAvailable() {
        if (!mailService.canSendMail()) {
            throw BusinessException.keyed(500, MAIL_ERROR_MESSAGE);
        }
    }

    private void ensureSendAllowed(String email, String clientIp) {
        LocalDateTime now = LocalDateTime.now();
        String normalizedEmail = normalizeEmail(email);

        LocalDateTime emailCooldownEnd = emailSendCooldown.get(normalizedEmail);
        if (emailCooldownEnd != null && emailCooldownEnd.isAfter(now)) {
            throw BusinessException.keyed(429, "verify.email_rate_limited");
        }

        LocalDateTime ipCooldownEnd = ipSendCooldown.get(clientIp);
        if (ipCooldownEnd != null && ipCooldownEnd.isAfter(now)) {
            throw BusinessException.keyed(429, "verify.ip_rate_limited");
        }

        DailySendCounter dailyCounter = ipDailyCounter.get(clientIp);
        if (dailyCounter != null && LocalDate.now().equals(dailyCounter.date()) && dailyCounter.count() >= IP_DAILY_LIMIT) {
            throw BusinessException.keyed(429, "verify.ip_daily_limit");
        }
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private void cleanup() {
        LocalDateTime now = LocalDateTime.now();
        codeStore.entrySet().removeIf(entry -> entry.getValue().expireAt().isBefore(now));
        emailSendCooldown.entrySet().removeIf(entry -> entry.getValue().isBefore(now));
        ipSendCooldown.entrySet().removeIf(entry -> entry.getValue().isBefore(now));
        LocalDate today = LocalDate.now();
        ipDailyCounter.entrySet().removeIf(entry -> !today.equals(entry.getValue().date()));
    }

    private record VerificationCodeEntry(String code, LocalDateTime expireAt) {
    }

    private record DailySendCounter(LocalDate date, int count) {
    }
}
