package com.dnsneko.backend.service;

import cn.hutool.core.util.RandomUtil;
import com.dnsneko.backend.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class RegisterVerificationService {

    private static final int CODE_EXPIRE_MINUTES = 10;
    private static final int SEND_INTERVAL_SECONDS = 60;
    private static final int IP_DAILY_LIMIT = 10;
    private static final int VERIFY_ATTEMPT_LIMIT = 3;
    private static final int VERIFY_WINDOW_SECONDS = 60;
    private static final String MAIL_ERROR_MESSAGE = "mail.register_unavailable";

    private final MailService mailService;

    private final ConcurrentHashMap<String, VerificationCodeEntry> codeStore = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, LocalDateTime> emailSendCooldown = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, LocalDateTime> ipSendCooldown = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, DailySendCounter> ipDailyCounter = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AttemptWindow> verifyAttempts = new ConcurrentHashMap<>();

    public void sendRegisterCode(String username, String email, String clientIp) {
        sendCode(username, email, clientIp, "注册验证码", "<p>您的注册验证码为 <strong>%s</strong>，10分钟内有效。</p><br /><p>欢迎加入 DnsNeko !</p>", MAIL_ERROR_MESSAGE);
    }

    public void sendCode(String email, String clientIp, String mailTitle, String mailContentTemplate, String mailErrorMessage) {
        sendCode(null, email, clientIp, mailTitle, mailContentTemplate, mailErrorMessage);
    }

    public void sendCode(String username, String email, String clientIp, String mailTitle, String mailContentTemplate, String mailErrorMessage) {
        cleanup();
        ensureMailAvailable();
        ensureSendAllowed(email, clientIp);

        String code = RandomUtil.randomNumbers(6);
        try {
            MailService.MailSendResult result = mailService.sendMail(
                    email,
                    mailTitle,
                    String.format(mailContentTemplate, code),
                    username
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
        codeStore.put(normalizeEmail(email), new VerificationCodeEntry(code, now.plusMinutes(CODE_EXPIRE_MINUTES)));
        emailSendCooldown.put(normalizeEmail(email), now.plusSeconds(SEND_INTERVAL_SECONDS));
        ipSendCooldown.put(clientIp, now.plusSeconds(SEND_INTERVAL_SECONDS));
        ipDailyCounter.compute(clientIp, (key, current) -> {
            LocalDate today = LocalDate.now();
            if (current == null || !today.equals(current.date())) {
                return new DailySendCounter(today, 1);
            }
            return new DailySendCounter(today, current.count() + 1);
        });
    }

    /**
     * 注册验证码校验限流：同一邮箱每分钟最多尝试 3 次。
     */
    public void ensureVerifyAttemptAllowed(String email) {
        cleanup();
        String key = normalizeEmail(email);
        LocalDateTime now = LocalDateTime.now();
        AttemptWindow updated = verifyAttempts.compute(key, (ignored, current) -> {
            if (current == null || !now.isBefore(current.windowStart().plusSeconds(VERIFY_WINDOW_SECONDS))) {
                return new AttemptWindow(now, 1);
            }
            return new AttemptWindow(current.windowStart(), current.count() + 1);
        });
        if (updated != null && updated.count() > VERIFY_ATTEMPT_LIMIT) {
            throw BusinessException.keyed(429, "verify.email_attempt_limited");
        }
    }

    public void verifyCode(String email, String code) {
        cleanup();
        VerificationCodeEntry entry = codeStore.get(normalizeEmail(email));
        if (entry == null || entry.expireAt().isBefore(LocalDateTime.now()) || !entry.code().equals(code)) {
            throw BusinessException.keyed(400, "verify.email_code_invalid");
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
        verifyAttempts.entrySet().removeIf(entry -> !now.isBefore(entry.getValue().windowStart().plusSeconds(VERIFY_WINDOW_SECONDS)));
    }

    private record VerificationCodeEntry(String code, LocalDateTime expireAt) {
    }

    private record DailySendCounter(LocalDate date, int count) {
    }

    private record AttemptWindow(LocalDateTime windowStart, int count) {
    }
}
