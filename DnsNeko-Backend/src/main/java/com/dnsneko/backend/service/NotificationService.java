package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.dnsneko.backend.entity.Message;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.entity.UserMessage;
import com.dnsneko.backend.mapper.MessageMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.mapper.UserMessageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final int BULK_NOTIFICATION_BATCH_SIZE = 200;
    private static final String UNIQUE_TAG_DEDUPE_PREFIX = "notification:unique-tag:";
    private static final Duration UNIQUE_TAG_DEDUPE_TTL = Duration.ofMinutes(2);

    private final MailService mailService;
    private final MessageMapper messageMapper;
    private final UserMapper userMapper;
    private final UserMessageMapper userMessageMapper;
    private final NotificationAsyncService notificationAsyncService;
    private final NotificationPreferenceService notificationPreferenceService;
    private final MessageTemplateService messageTemplateService;
    private final SystemConfigService systemConfigService;
    private final StringRedisTemplate stringRedisTemplate;

    @Transactional(rollbackFor = Exception.class)
    public void notifyUser(Long userId, String type, String title, String content, String mailPushKey) {
        notifyUser(userId, type, title, content, mailPushKey, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public void notifyUser(Long userId, String type, String title, String content, String mailPushKey, String uniqueTag) {
        if (userId == null) {
            return;
        }

        if (uniqueTag != null && !uniqueTag.isBlank() && !markUniqueTagIfAbsent(userId, uniqueTag)) {
            return;
        }

        boolean sendMail = notificationPreferenceService.canSendSystemMail(userId, mailPushKey, shouldSendMail(mailPushKey));
        dispatchAfterCommit(userId, type, title, content, mailPushKey, buildUserTag(userId, uniqueTag), sendMail);
    }

    @Transactional(rollbackFor = Exception.class)
    public void notifyUserByTemplate(Long userId, String templateKey, String mailPushKey) {
        notifyUserByTemplate(userId, templateKey, Collections.emptyMap(), mailPushKey);
    }

    @Transactional(rollbackFor = Exception.class)
    public void notifyUserByTemplate(Long userId, String templateKey, Map<String, ?> variables, String mailPushKey) {
        MessageTemplateService.RenderedMessage message = messageTemplateService.render(templateKey, variables);
        notifyUser(userId, message.type(), message.title(), message.content(), mailPushKey);
    }

    @Transactional(rollbackFor = Exception.class)
    public void notifyUserByTemplateToEmail(Long userId, String templateKey, Map<String, ?> variables, String mailPushKey, String targetEmail) {
        MessageTemplateService.RenderedMessage message = messageTemplateService.render(templateKey, variables);
        if (userId == null) {
            return;
        }
        boolean sendMail = notificationPreferenceService.canSendSystemMail(userId, mailPushKey, shouldSendMail(mailPushKey));
        dispatchAfterCommitWithEmail(userId, message.type(), message.title(), message.content(), mailPushKey, null, sendMail, targetEmail);
    }

    @Transactional(rollbackFor = Exception.class)
    public void notifyUserByTemplate(Long userId, String templateKey, Map<String, ?> variables, String mailPushKey, String uniqueTag) {
        MessageTemplateService.RenderedMessage message = messageTemplateService.render(templateKey, variables);
        notifyUser(userId, message.type(), message.title(), message.content(), mailPushKey, uniqueTag);
    }

    @Transactional(rollbackFor = Exception.class)
    public void notifyUserOncePerDay(Long userId, String type, String title, String content, String mailPushKey) {
        notifyUserOncePerDay(userId, type, title, content, mailPushKey, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public void notifyUserOncePerDay(Long userId, String type, String title, String content, String mailPushKey, String uniqueTag) {
        if (uniqueTag != null && !uniqueTag.isBlank()) {
            if (hasSentByUniqueTag(userId, uniqueTag)) {
                return;
            }
        } else if (hasSentSameContent(userId, title, content)) {
            return;
        }
        notifyUser(userId, type, title, content, mailPushKey, uniqueTag);
    }

    @Transactional(rollbackFor = Exception.class)
    public void notifyUserByTemplateOncePerDay(Long userId, String templateKey, Map<String, ?> variables, String mailPushKey) {
        notifyUserByTemplateOncePerDay(userId, templateKey, variables, mailPushKey, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public void notifyUserByTemplateOncePerDay(Long userId, String templateKey, Map<String, ?> variables, String mailPushKey, String uniqueTag) {
        MessageTemplateService.RenderedMessage message = messageTemplateService.render(templateKey, variables);
        notifyUserOncePerDay(userId, message.type(), message.title(), message.content(), mailPushKey, uniqueTag);
    }

    @Transactional(rollbackFor = Exception.class)
    public void notifyUsers(List<Long> userIds, String type, String title, String content, String mailPushKey) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        for (Long userId : userIds) {
            notifyUser(userId, type, title, content, mailPushKey);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void notifyUsersByTemplate(List<Long> userIds, String templateKey, Map<String, ?> variables, String mailPushKey) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        Map<String, Object> safeVariables = variables == null ? Collections.emptyMap() : new HashMap<>(variables);
        for (Long userId : userIds) {
            notifyUserByTemplate(userId, templateKey, safeVariables, mailPushKey);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void notifyUsersWithPersonalizedContent(Map<Long, PersonalizedNotificationContent> contentByUserId, String mailPushKey) {
        if (contentByUserId == null || contentByUserId.isEmpty()) {
            return;
        }
        boolean backendMailEnabled = shouldSendMail(mailPushKey);
        LocalDateTime now = LocalDateTime.now();
        List<Message> messageBatch = new ArrayList<>(Math.min(contentByUserId.size(), BULK_NOTIFICATION_BATCH_SIZE));
        List<UserMessage> userMessageBatch = new ArrayList<>(Math.min(contentByUserId.size(), BULK_NOTIFICATION_BATCH_SIZE));
        List<Long> mailTargetUserIds = new ArrayList<>();
        List<String> mailTitles = new ArrayList<>();
        List<String> mailContents = new ArrayList<>();

        for (Map.Entry<Long, PersonalizedNotificationContent> entry : contentByUserId.entrySet()) {
            Long userId = entry.getKey();
            PersonalizedNotificationContent content = entry.getValue();
            if (userId == null || content == null || content.title() == null || content.content() == null || content.type() == null) {
                continue;
            }
            User user = userMapper.selectById(userId);
            String contentWithUsername = user == null
                    ? content.content()
                    : mailService.formatContentWithUsername(content.content(), user.getUsername());

            Long messageId = IdWorker.getId();
            Message message = new Message();
            message.setId(messageId);
            message.setType(content.type());
            message.setTargetType(1);
            boolean sendMail = notificationPreferenceService.canSendSystemMail(userId, mailPushKey, backendMailEnabled);
            message.setSendEmail(sendMail ? 1 : 0);
            message.setTitle(content.title());
            message.setContent(contentWithUsername);
            message.setTags(null);
            message.setPublishTime(now);
            message.setCreatedAt(now);
            message.setUpdatedAt(now);
            messageBatch.add(message);

            UserMessage userMessage = new UserMessage();
            userMessage.setId(IdWorker.getId());
            userMessage.setUserId(userId);
            userMessage.setMessageId(messageId);
            userMessage.setIsRead(0);
            userMessage.setCreatedAt(now);
            userMessageBatch.add(userMessage);

            if (sendMail) {
                mailTargetUserIds.add(userId);
                mailTitles.add(content.title());
                mailContents.add(contentWithUsername);
            }

            if (messageBatch.size() >= BULK_NOTIFICATION_BATCH_SIZE) {
                messageMapper.insertBatch(messageBatch);
                userMessageMapper.insertBatch(userMessageBatch);
                messageBatch.clear();
                userMessageBatch.clear();
            }
        }

        if (!messageBatch.isEmpty()) {
            messageMapper.insertBatch(messageBatch);
            userMessageMapper.insertBatch(userMessageBatch);
        }

        if (!mailTargetUserIds.isEmpty()) {
            dispatchPersonalizedEmailsAfterCommit(mailTargetUserIds, mailTitles, mailContents);
        }
    }

    public boolean shouldSendMail(String key) {
        if (key == null || key.isBlank()) {
            return false;
        }
        String config = systemConfigService.getConfigValue("mail_push_events");
        if (config == null || config.isBlank()) {
            return false;
        }
        Set<String> enabled = Arrays.stream(config.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .collect(Collectors.toSet());
        return enabled.contains(key);
    }

    public List<String> getEnabledPushEvents() {
        String config = systemConfigService.getConfigValue("mail_push_events");
        if (config == null || config.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(config.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .toList();
    }

    private void dispatchAfterCommit(Long userId, String type, String title, String content, String mailPushKey, String uniqueTag, boolean sendMail) {
        Runnable task = () -> notificationAsyncService.dispatchUserNotification(userId, type, title, content, mailPushKey, uniqueTag, sendMail);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            task.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                task.run();
            }
        });
    }

    private void dispatchPersonalizedEmailsAfterCommit(List<Long> userIds, List<String> titles, List<String> contents) {
        Runnable task = () -> notificationAsyncService.dispatchPersonalizedManualMessageEmails(userIds, titles, contents);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            task.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                task.run();
            }
        });
    }

    private void dispatchAfterCommitWithEmail(Long userId, String type, String title, String content, String mailPushKey, String uniqueTag, boolean sendMail, String targetEmail) {
        Runnable task = () -> notificationAsyncService.dispatchUserNotificationWithEmailOverride(userId, type, title, content, mailPushKey, uniqueTag, sendMail, targetEmail);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            task.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                task.run();
            }
        });
    }

    private boolean hasSentSameContent(Long userId, String title, String content) {
        if (userId == null || title == null || content == null) {
            return false;
        }
        User user = userMapper.selectById(userId);
        String expectedContent = user == null ? content : mailService.formatContentWithUsername(content, user.getUsername());
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        List<UserMessage> userMessages = userMessageMapper.selectList(new LambdaQueryWrapper<UserMessage>()
                .eq(UserMessage::getUserId, userId)
                .ge(UserMessage::getCreatedAt, startOfDay)
                .orderByDesc(UserMessage::getCreatedAt));
        for (UserMessage userMessage : userMessages) {
            Message message = messageMapper.selectById(userMessage.getMessageId());
            if (message == null) {
                continue;
            }
            if (title.equals(message.getTitle()) && expectedContent.equals(message.getContent())) {
                return true;
            }
        }
        return false;
    }

    public boolean hasSentByUniqueTag(Long userId, String uniqueTag) {
        String normalizedTag = buildUserTag(userId, uniqueTag);
        if (normalizedTag == null || normalizedTag.isBlank()) {
            return false;
        }
        return messageMapper.selectCount(new LambdaQueryWrapper<Message>()
                .eq(Message::getTargetType, 1)
                .eq(Message::getTags, normalizedTag)) > 0;
    }

    private boolean markUniqueTagIfAbsent(Long userId, String uniqueTag) {
        String normalizedTag = buildUserTag(userId, uniqueTag);
        if (normalizedTag == null || normalizedTag.isBlank()) {
            return true;
        }
        if (hasSentByUniqueTag(userId, uniqueTag)) {
            return false;
        }
        Boolean marked = stringRedisTemplate.opsForValue()
                .setIfAbsent(UNIQUE_TAG_DEDUPE_PREFIX + normalizedTag, "1", UNIQUE_TAG_DEDUPE_TTL);
        return Boolean.TRUE.equals(marked);
    }

    private String buildUserTag(Long userId, String uniqueTag) {
        if (userId == null || uniqueTag == null || uniqueTag.isBlank()) {
            return null;
        }
        return "user:" + userId + ":" + uniqueTag;
    }

    public record PersonalizedNotificationContent(String type, String title, String content) {
    }
}
