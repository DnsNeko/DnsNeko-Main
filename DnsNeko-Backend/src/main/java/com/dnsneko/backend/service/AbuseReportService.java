package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.dto.AbuseReportSubmitRequest;
import com.dnsneko.backend.entity.Admin;
import com.dnsneko.backend.entity.AbuseReport;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.AdminMapper;
import com.dnsneko.backend.mapper.AbuseReportMapper;
import com.dnsneko.backend.mapper.RootDomainMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AbuseReportService {

    private static final int DAILY_LIMIT = 10;
    private static final String DEFAULT_ADMIN_EMAIL = "admin@dnsneko.com";
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AdminMapper adminMapper;
    private final AbuseReportMapper abuseReportMapper;
    private final RootDomainMapper rootDomainMapper;
    private final RegisterVerificationService registerVerificationService;
    private final SystemConfigService systemConfigService;
    private final MailService mailService;

    public void sendEmailCode(String email, String clientIp) {
        assertOnlineReportAvailable();
        registerVerificationService.sendCode(
                normalizeEmail(email),
                clientIp,
                "举报/投诉邮箱验证码",
                "您正在提交域名举报，本次验证码为 <strong>%s</strong>，10分钟内有效。若非本人操作，请忽略本邮件。",
                "mail.abuse_report_unavailable"
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public void submit(AbuseReportSubmitRequest request, String clientIp) {
        assertOnlineReportAvailable();
        String email = normalizeEmail(request.getEmail());
        List<String> normalizedDomains = normalizeDomains(request.getDomains());
        if (normalizedDomains.isEmpty()) {
            throw new BusinessException(400, "请至少填写一个举报域名");
        }
        validateDomainsBelongToPlatform(normalizedDomains);
        String content = normalizeContent(request.getContent());
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(400, "举报内容不能为空");
        }
        if (content.length() > 500) {
            throw new BusinessException(400, "举报内容不能超过500字");
        }
        ensureDailyLimit(email, clientIp);
        registerVerificationService.verifyCode(email, request.getEmailCode().trim());

        AbuseReport abuseReport = new AbuseReport();
        abuseReport.setDomains(String.join(",", normalizedDomains));
        abuseReport.setContent(content);
        abuseReport.setReporterEmail(email);
        abuseReport.setReporterIp(clientIp);
        abuseReportMapper.insert(abuseReport);
        registerVerificationService.consumeCode(email);

        notifyAdmin(abuseReport, normalizedDomains);
    }

    public boolean isOnlineReportEnabled() {
        return "true".equalsIgnoreCase(systemConfigService.getConfigValue("frontend_abuse_report_enabled"));
    }

    private void assertOnlineReportAvailable() {
        if (!isOnlineReportEnabled() || isDefaultAdminEmail()) {
            throw new BusinessException(400, "当前在线举报暂不可用，请发送邮件至平台举报邮箱");
        }
        if (!mailService.canSendMail()) {
            throw new BusinessException(400, "当前在线举报暂不可用，请发送邮件至平台举报邮箱");
        }
    }

    private void ensureDailyLimit(String email, String clientIp) {
        LocalDateTime todayStart = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        long emailCount = abuseReportMapper.selectCount(new LambdaQueryWrapper<AbuseReport>()
                .eq(AbuseReport::getReporterEmail, email)
                .ge(AbuseReport::getCreatedAt, todayStart));
        long ipCount = abuseReportMapper.selectCount(new LambdaQueryWrapper<AbuseReport>()
                .eq(AbuseReport::getReporterIp, clientIp)
                .ge(AbuseReport::getCreatedAt, todayStart));
        if (emailCount >= DAILY_LIMIT || ipCount >= DAILY_LIMIT) {
            throw new BusinessException(429, "当日举报次数过多，如有补充信息或新的举报请发送邮件至平台举报邮箱");
        }
    }

    private void validateDomainsBelongToPlatform(List<String> domains) {
        for (String domain : domains) {
            String rootDomain = extractRootDomain(domain);
            RootDomain matched = rootDomainMapper.selectOne(new LambdaQueryWrapper<RootDomain>()
                    .eq(RootDomain::getDomain, rootDomain)
                    .last("LIMIT 1"));
            if (matched == null) {
                throw new BusinessException(400, "举报域名" + domain + "不属于本站，请检查");
            }
        }
    }

    private String extractRootDomain(String domain) {
        String normalized = domain == null ? "" : domain.trim().toLowerCase(Locale.ROOT);
        String[] parts = normalized.split("\\.");
        if (parts.length < 2) {
            throw new BusinessException(400, "举报域名格式不正确：" + domain);
        }
        return parts[parts.length - 2] + "." + parts[parts.length - 1];
    }

    private List<String> normalizeDomains(List<String> domains) {
        Set<String> uniqueDomains = new LinkedHashSet<>();
        if (domains != null) {
            for (String domain : domains) {
                String normalized = domain == null ? "" : domain.trim().toLowerCase(Locale.ROOT);
                if (StringUtils.hasText(normalized)) {
                    uniqueDomains.add(normalized);
                }
            }
        }
        return List.copyOf(uniqueDomains);
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeContent(String content) {
        return content == null ? "" : content.trim();
    }

    private boolean isDefaultAdminEmail() {
        String adminEmail = getAdminNotificationEmail();
        return DEFAULT_ADMIN_EMAIL.equals(adminEmail);
    }

    private void notifyAdmin(AbuseReport abuseReport, List<String> domains) {
        String adminEmail = getAdminNotificationEmail();
        if (!StringUtils.hasText(adminEmail) || DEFAULT_ADMIN_EMAIL.equals(adminEmail)) {
            return;
        }
        try {
            String domainLines = domains.stream()
                    .map(HtmlUtils::htmlEscape)
                    .collect(Collectors.joining("<br/>"));
            String content = "<div style=\"font-family:Arial,sans-serif;line-height:1.8;color:#303133;\">"
                    + "<h2>收到新的用户举报</h2>"
                    + "<p><strong>举报域名：</strong><br/>" + domainLines + "</p>"
                    + "<p><strong>举报内容：</strong><br/>" + HtmlUtils.htmlEscape(abuseReport.getContent()) + "</p>"
                    + "<p><strong>举报人邮箱：</strong>" + HtmlUtils.htmlEscape(abuseReport.getReporterEmail()) + "</p>"
                    + "<p><strong>举报 IP：</strong>" + HtmlUtils.htmlEscape(abuseReport.getReporterIp()) + "</p>"
                    + "<p><strong>提交时间：</strong>" + abuseReport.getCreatedAt().format(TIME_FORMATTER) + "</p>"
                    + "</div>";
            mailService.sendMail(adminEmail, "新的用户举报通知", content);
        } catch (Exception e) {
            log.error("Failed to send abuse report mail", e);
        }
    }

    public Map<String, String> buildPublicStatus() {
        return Map.of(
                "frontend_abuse_report_enabled", String.valueOf(isOnlineReportEnabled()),
                "frontend_abuse_report_available", String.valueOf(isOnlineReportEnabled() && !isDefaultAdminEmail() && mailService.canSendMail())
        );
    }

    private String getAdminNotificationEmail() {
        Admin admin = adminMapper.selectById(1L);
        if (admin == null) {
            return DEFAULT_ADMIN_EMAIL;
        }
        String email = normalizeEmail(admin.getEmail());
        return StringUtils.hasText(email) ? email : DEFAULT_ADMIN_EMAIL;
    }
}
