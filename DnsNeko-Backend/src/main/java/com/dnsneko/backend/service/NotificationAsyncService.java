package com.dnsneko.backend.service;

import com.dnsneko.backend.entity.Message;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.entity.UserMessage;
import com.dnsneko.backend.mapper.MessageMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.mapper.UserMessageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationAsyncService {

    private static final int MANUAL_MAIL_USER_BATCH_SIZE = 200;

    private final MessageMapper messageMapper;
    private final UserMessageMapper userMessageMapper;
    private final UserMapper userMapper;
    private final MailService mailService;
    private final NotificationPreferenceService notificationPreferenceService;

    @Async("notificationExecutor")
    @Transactional(rollbackFor = Exception.class)
    public void dispatchUserNotification(Long userId, String type, String title, String content, String mailPushKey, String uniqueTag, boolean sendMail) {
        if (userId == null) {
            return;
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            return;
        }
        String contentWithUsername = mailService.formatContentWithUsername(content, user.getUsername());

        Message message = new Message();
        message.setType(type);
        message.setTargetType(1);
        message.setSendEmail(sendMail ? 1 : 0);
        message.setTitle(title);
        message.setContent(contentWithUsername);
        message.setTags(uniqueTag);
        message.setPublishTime(LocalDateTime.now());
        messageMapper.insert(message);

        UserMessage userMessage = new UserMessage();
        userMessage.setUserId(userId);
        userMessage.setMessageId(message.getId());
        userMessage.setIsRead(0);
        userMessageMapper.insert(userMessage);

        if (sendMail) {
            try {
                mailService.sendMail(user.getEmail(), title, contentWithUsername);
            } catch (Exception e) {
                log.error("Failed to send notification mail to user {}: {}", userId, e.getMessage(), e);
            }
        }
    }

    @Async("notificationExecutor")
    @Transactional(rollbackFor = Exception.class)
    public void dispatchUserNotificationWithEmailOverride(Long userId, String type, String title, String content, String mailPushKey, String uniqueTag, boolean sendMail, String targetEmail) {
        if (userId == null) {
            return;
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            return;
        }
        String contentWithUsername = mailService.formatContentWithUsername(content, user.getUsername());

        Message message = new Message();
        message.setType(type);
        message.setTargetType(1);
        message.setSendEmail(sendMail ? 1 : 0);
        message.setTitle(title);
        message.setContent(contentWithUsername);
        message.setTags(uniqueTag);
        message.setPublishTime(LocalDateTime.now());
        messageMapper.insert(message);

        UserMessage userMessage = new UserMessage();
        userMessage.setUserId(userId);
        userMessage.setMessageId(message.getId());
        userMessage.setIsRead(0);
        userMessageMapper.insert(userMessage);

        if (sendMail) {
            String email = targetEmail;
            if (email == null || email.isBlank()) {
                email = user.getEmail();
            }
            try {
                mailService.sendMail(email, title, contentWithUsername);
            } catch (Exception e) {
                log.error("Failed to send notification mail to user {}: {}", userId, e.getMessage(), e);
            }
        }
    }

    @Async("notificationExecutor")
    public void dispatchManualMessageEmails(Iterable<Long> userIds, String title, String content) {
        if (userIds == null) {
            return;
        }
        List<Long> uniqueUserIds = new ArrayList<>();
        LinkedHashSet<Long> seenUserIds = new LinkedHashSet<>();
        for (Long userId : userIds) {
            if (userId != null && seenUserIds.add(userId)) {
                uniqueUserIds.add(userId);
            }
        }
        for (int index = 0; index < uniqueUserIds.size(); index += MANUAL_MAIL_USER_BATCH_SIZE) {
            List<Long> batchUserIds = uniqueUserIds.subList(index, Math.min(index + MANUAL_MAIL_USER_BATCH_SIZE, uniqueUserIds.size()));
            List<User> users = userMapper.selectBatchIds(batchUserIds);
            for (User user : users) {
                if (user == null || user.getId() == null) {
                    continue;
                }
                if (!notificationPreferenceService.canSendManualMail(user.getId())) {
                    continue;
                }
                if (user.getEmail() == null || user.getEmail().isBlank()) {
                    continue;
                }
                try {
                    mailService.sendMail(user.getEmail(), title, content, user.getUsername());
                } catch (Exception e) {
                    log.error("Failed to send manual message mail to user {}: {}", user.getId(), e.getMessage(), e);
                }
            }
        }
    }

    @Async("notificationExecutor")
    public void dispatchPersonalizedManualMessageEmails(List<Long> userIds, List<String> titles, List<String> contents) {
        if (userIds == null || titles == null || contents == null) {
            return;
        }
        int total = Math.min(userIds.size(), Math.min(titles.size(), contents.size()));
        if (total <= 0) {
            return;
        }
        for (int index = 0; index < total; index += MANUAL_MAIL_USER_BATCH_SIZE) {
            int batchEnd = Math.min(index + MANUAL_MAIL_USER_BATCH_SIZE, total);
            List<Long> batchUserIds = new ArrayList<>();
            List<String> batchTitles = new ArrayList<>();
            List<String> batchContents = new ArrayList<>();
            for (int i = index; i < batchEnd; i++) {
                Long userId = userIds.get(i);
                if (userId == null) {
                    continue;
                }
                batchUserIds.add(userId);
                batchTitles.add(titles.get(i));
                batchContents.add(contents.get(i));
            }
            if (batchUserIds.isEmpty()) {
                continue;
            }
            List<User> users = userMapper.selectBatchIds(batchUserIds);
            for (User user : users) {
                if (user == null || user.getId() == null) {
                    continue;
                }
                int contentIndex = batchUserIds.indexOf(user.getId());
                if (contentIndex < 0) {
                    continue;
                }
                if (user.getEmail() == null || user.getEmail().isBlank()) {
                    continue;
                }
                try {
                    mailService.sendMail(user.getEmail(), batchTitles.get(contentIndex), batchContents.get(contentIndex), user.getUsername());
                } catch (Exception e) {
                    log.error("Failed to send personalized manual message mail to user {}: {}", user.getId(), e.getMessage(), e);
                }
            }
        }
    }
}
