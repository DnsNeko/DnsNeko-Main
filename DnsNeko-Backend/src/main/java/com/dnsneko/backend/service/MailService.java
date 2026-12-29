package com.dnsneko.backend.service;

import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.dto.EmailTestRequest;
import com.dnsneko.backend.exception.BusinessException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.serializer.SerializationException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;

/**
 * 邮件发送服务
 */
@Service
@RequiredArgsConstructor
public class MailService {

    private static final String DEFAULT_MAIL_CONFIG_CACHE_KEY = "default";
    private static final long MAIL_SEND_INTERVAL_MS = 1000L;

    private final Object mailSendLock = new Object();
    private long lastMailSendAtMs = 0L;

    private static final String MAIL_ENABLED_KEY = "mail_enabled";
    private static final String SMTP_HOST_KEY = "smtp_host";
    private static final String SMTP_PORT_KEY = "smtp_port";
    private static final String SMTP_USERNAME_KEY = "smtp_username";
    private static final String SMTP_PASSWORD_KEY = "smtp_password";
    private static final String SMTP_PROTOCOL_KEY = "smtp_protocol";
    private static final String SMTP_SSL_ENABLED_KEY = "smtp_ssl_enabled";
    private static final String MAIL_FROM_NAME_KEY = "mail_from_name";
    private static final String MAIL_TEMPLATE_SUBJECT_KEY = "mail_template_subject";
    private static final String MAIL_TEMPLATE_CONTENT_KEY = "mail_template_content";

    private final SystemConfigService systemConfigService;
    private final CacheManager cacheManager;

    public String sendTestMail(EmailTestRequest request) {
        MailSendResult result = sendMail(request.getEmail(), "测试邮件", "这是一封来自 DnsNeko 的测试邮件，说明当前 SMTP 配置和邮件模板可正常工作。", true);
        if (!result.getSuccess()) {
            throw new BusinessException(400, result.getMessage());
        }
        return result.getMessage();
    }

    public MailSendResult sendMail(String to, String title, String content) {
        return sendMail(to, title, content, false);
    }

    public MailSendResult sendMail(String to, String title, String content, String username) {
        return sendMail(to, title, formatContentWithUsername(content, username), false);
    }

    public MailSendResult sendMail(String to, String title, String content, boolean forceRequireEnabled) {
        if (to == null || to.trim().isEmpty()) {
            return new MailSendResult(false, false, "收件邮箱不能为空");
        }
        MailConfig config = loadMailConfig();
        if (!config.isConfigured()) {
            return new MailSendResult(false, false, "SMTP账号未配置或配置不完整，无法发送邮件");
        }
        if (!config.enabled()) {
            String message = "邮件功能未启用，已跳过发送";
            if (forceRequireEnabled) {
                return new MailSendResult(false, false, message);
            }
            return new MailSendResult(true, false, message);
        }

        try {
            JavaMailSenderImpl sender = buildSender(config);
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setTo(to);
            helper.setSubject(applyTemplate(config.templateSubject(), title, content));
            helper.setText(applyTemplate(config.templateContent(), title, content), true);
            helper.setFrom(new InternetAddress(config.username(), config.fromName(), StandardCharsets.UTF_8.name()));
            sendWithInterval(sender, message);
            return new MailSendResult(true, true, "邮件发送成功");
        } catch (MessagingException e) {
            throw new BusinessException(500, "邮件构建失败：" + e.getMessage());
        } catch (Exception e) {
            throw new BusinessException(500, "邮件发送失败：" + e.getMessage());
        }
    }

    public boolean canSendMail() {
        MailConfig config = loadMailConfig();
        return config.enabled() && config.isConfigured();
    }

    public String getMailUnavailableReason(boolean requireEnabled) {
        MailConfig config = loadMailConfig();
        if (!config.isConfigured()) {
            return "请先完整配置并保存 SMTP 账号信息";
        }
        if (requireEnabled && !config.enabled()) {
            return "请先启用邮件功能并保存配置";
        }
        return "可发送";
    }

    private void sendWithInterval(JavaMailSenderImpl sender, MimeMessage message) throws MessagingException {
        synchronized (mailSendLock) {
            long now = System.currentTimeMillis();
            long waitMs = lastMailSendAtMs + MAIL_SEND_INTERVAL_MS - now;
            if (waitMs > 0) {
                try {
                    Thread.sleep(waitMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new BusinessException(500, "邮件发送被中断");
                }
            }
            sender.send(message);
            lastMailSendAtMs = System.currentTimeMillis();
        }
    }

    private JavaMailSenderImpl buildSender(MailConfig config) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(config.host());
        sender.setPort(config.port());
        sender.setUsername(config.username());
        sender.setPassword(config.password());
        sender.setProtocol(config.protocol());
        sender.setDefaultEncoding(StandardCharsets.UTF_8.name());

        Properties properties = sender.getJavaMailProperties();
        properties.put("mail.transport.protocol", config.protocol());
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.starttls.enable", String.valueOf(!config.sslEnabled()));
        properties.put("mail.smtp.ssl.enable", String.valueOf(config.sslEnabled()));
        properties.put("mail.smtp.timeout", "10000");
        properties.put("mail.smtp.connectiontimeout", "10000");
        properties.put("mail.smtp.writetimeout", "10000");
        return sender;
    }

    private MailConfig loadMailConfig() {
        Cache cache = cacheManager.getCache(RedisCacheConfig.MAIL_CONFIG_CACHE);
        if (cache != null) {
            try {
                MailConfig cached = cache.get(DEFAULT_MAIL_CONFIG_CACHE_KEY, MailConfig.class);
                if (cached != null) {
                    return cached;
                }
            } catch (SerializationException e) {
                cache.evict(DEFAULT_MAIL_CONFIG_CACHE_KEY);
            }
        }
        boolean enabled = Boolean.parseBoolean(systemConfigService.getConfigValue(MAIL_ENABLED_KEY));
        String host = trim(systemConfigService.getConfigValue(SMTP_HOST_KEY));
        int port = parsePort(systemConfigService.getConfigValue(SMTP_PORT_KEY));
        String username = trim(systemConfigService.getConfigValue(SMTP_USERNAME_KEY));
        String password = trim(systemConfigService.getConfigValue(SMTP_PASSWORD_KEY));
        String protocol = defaultIfBlank(systemConfigService.getConfigValue(SMTP_PROTOCOL_KEY), "smtp");
        boolean sslEnabled = Boolean.parseBoolean(defaultIfBlank(systemConfigService.getConfigValue(SMTP_SSL_ENABLED_KEY), "true"));
        String fromName = defaultIfBlank(systemConfigService.getConfigValue(MAIL_FROM_NAME_KEY), "DnsNeko");
        String templateSubject = defaultIfBlank(systemConfigService.getConfigValue(MAIL_TEMPLATE_SUBJECT_KEY), "{{title}}");
        String templateContent = defaultIfBlank(systemConfigService.getConfigValue(MAIL_TEMPLATE_CONTENT_KEY), "<div>{{content}}</div>");
        MailConfig config = new MailConfig(enabled, host, port, username, password, protocol, sslEnabled, fromName, templateSubject, templateContent);
        if (cache != null) {
            cache.put(DEFAULT_MAIL_CONFIG_CACHE_KEY, config);
        }
        return config;
    }

    private int parsePort(String portValue) {
        try {
            return Integer.parseInt(defaultIfBlank(portValue, "465"));
        } catch (NumberFormatException e) {
            throw new BusinessException(400, "SMTP端口配置无效");
        }
    }

    private String applyTemplate(String template, String title, String content) {
        return template.replace("{{title}}", defaultIfBlank(title, ""))
                .replace("{{content}}", defaultIfBlank(content, ""));
    }

    public String formatContentWithUsername(String content, String username) {
        if (!StringUtils.hasText(username)) {
            return defaultIfBlank(content, "");
        }
        String safeContent = defaultIfBlank(content, "");
        String normalizedUsername = username.trim();
        String usernameLine = "<h5 style=\"margin: 10px 0\">\uD83D\uDC4B Hello, <strong style='background-image:linear-gradient(90deg,#4b8dff 20%,#1366EC 52%,#856EFA 82%);color:transparent;-webkit-background-clip:text;background-clip:text;'>" + normalizedUsername + "</strong>.</h5>";
        String normalizedContent = safeContent
                .replaceAll("<[^>]+>", " ")
                .replace("&nbsp;", " ")
                .replaceAll("\\s+", " ")
                .trim()
                .toLowerCase(Locale.ROOT);
        String normalizedGreeting = ("Hello, " + normalizedUsername)
                .toLowerCase(Locale.ROOT);
        if (normalizedContent.contains(normalizedGreeting)) {
            return safeContent;
        }
        if (safeContent.isBlank()) {
            return usernameLine;
        }
        return usernameLine + "" + safeContent;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private String defaultIfBlank(String value, String defaultValue) {
        return value == null || value.trim().isEmpty() ? defaultValue : value.trim();
    }

    public static record MailConfig(boolean enabled, String host, int port, String username, String password,
                                    String protocol, boolean sslEnabled, String fromName,
                                    String templateSubject, String templateContent) {
        boolean isConfigured() {
            return !host.isEmpty() && port > 0 && !username.isEmpty() && !password.isEmpty();
        }
    }

    @Data
    @AllArgsConstructor
    public static class MailSendResult {
        private Boolean success;
        private Boolean sent;
        private String message;
    }
}
