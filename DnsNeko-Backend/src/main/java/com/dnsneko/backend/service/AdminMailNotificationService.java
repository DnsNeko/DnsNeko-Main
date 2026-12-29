package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.entity.Admin;
import com.dnsneko.backend.mapper.AdminMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminMailNotificationService {

    private static final Long PRIMARY_ADMIN_ID = 1L;
    private static final String DEFAULT_ADMIN_EMAIL = "admin@dnsneko.com";

    private final AdminMapper adminMapper;
    private final MailService mailService;
    private final MessageTemplateService messageTemplateService;
    private final NotificationService notificationService;

    public void notifyByTemplate(String templateKey, String mailPushKey) {
        notifyByTemplate(templateKey, Collections.emptyMap(), mailPushKey);
    }

    public void notifyByTemplate(String templateKey, Map<String, ?> variables, String mailPushKey) {
        if (!notificationService.shouldSendMail(mailPushKey)) {
            return;
        }
        if (!mailService.canSendMail()) {
            return;
        }

        Admin admin = getNotificationAdmin();
        if (admin == null || !canSendToAdmin(admin.getEmail())) {
            return;
        }

        MessageTemplateService.RenderedMessage message = messageTemplateService.render(templateKey, variables);
        try {
            mailService.sendMail(admin.getEmail(), message.title(), message.content(), admin.getUsername());
        } catch (Exception e) {
            log.error("Failed to send admin notification mail for key {}: {}", mailPushKey, e.getMessage(), e);
        }
    }

    private Admin getNotificationAdmin() {
        Admin admin = adminMapper.selectById(PRIMARY_ADMIN_ID);
        if (admin != null) {
            return admin;
        }
        return adminMapper.selectOne(new LambdaQueryWrapper<Admin>().orderByAsc(Admin::getId).last("LIMIT 1"));
    }

    private boolean canSendToAdmin(String email) {
        if (!StringUtils.hasText(email)) {
            return false;
        }
        return !DEFAULT_ADMIN_EMAIL.equals(email.trim().toLowerCase(Locale.ROOT));
    }
}
