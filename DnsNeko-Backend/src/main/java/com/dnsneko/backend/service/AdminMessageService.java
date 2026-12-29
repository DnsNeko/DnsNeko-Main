package com.dnsneko.backend.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.dto.MessageSendRequest;
import com.dnsneko.backend.entity.Message;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.entity.UserMessage;
import com.dnsneko.backend.mapper.MessageMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.mapper.UserMessageMapper;
import com.dnsneko.backend.vo.AdminMessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 后台消息管理服务
 */
@Service
@RequiredArgsConstructor
public class AdminMessageService {

    private static final int USER_MESSAGE_INSERT_BATCH_SIZE = 500;
    private static final int BROADCAST_USER_PAGE_SIZE = 500;

    private final MessageMapper messageMapper;
    private final UserMessageMapper userMessageMapper;
    private final UserMapper userMapper;
    private final NotificationAsyncService notificationAsyncService;

    /**
     * 获取消息列表
     */
    public IPage<AdminMessageVO> getMessageList(Integer page, Integer size, String type, String keyword) {
        Page<Message> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Message> query = new LambdaQueryWrapper<>();

        if (type != null && !type.isEmpty()) {
            query.eq(Message::getType, type);
        }

        List<Long> matchedMessageIds = null;
        if (StringUtils.hasText(keyword)) {
            List<User> matchedUsers = userMapper.selectList(new LambdaQueryWrapper<User>()
                    .select(User::getId, User::getUsername, User::getEmail)
                    .and(wrapper -> wrapper.like(User::getUsername, keyword).or().like(User::getEmail, keyword)));
            if (!matchedUsers.isEmpty()) {
                List<Long> userIds = matchedUsers.stream().map(User::getId).toList();
                matchedMessageIds = userMessageMapper.selectList(new LambdaQueryWrapper<UserMessage>()
                                .select(UserMessage::getMessageId)
                                .in(UserMessage::getUserId, userIds))
                        .stream()
                        .map(UserMessage::getMessageId)
                        .distinct()
                        .toList();
            }

            List<Long> finalMatchedMessageIds = matchedMessageIds;
            query.and(wrapper -> {
                wrapper.like(Message::getTitle, keyword)
                        .or()
                        .like(Message::getContent, keyword);
                if (finalMatchedMessageIds != null && !finalMatchedMessageIds.isEmpty()) {
                    wrapper.or().in(Message::getId, finalMatchedMessageIds);
                }
            });
        }

        query.orderByDesc(Message::getId);

        IPage<Message> result = messageMapper.selectPage(pageParam, query);

        return result.convert(item -> {
            AdminMessageVO vo = BeanUtil.copyProperties(item, AdminMessageVO.class);
            if (Integer.valueOf(1).equals(item.getTargetType())) {
                UserMessage userMessage = userMessageMapper.selectOne(new LambdaQueryWrapper<UserMessage>()
                        .eq(UserMessage::getMessageId, item.getId())
                        .last("limit 1"));
                if (userMessage != null) {
                    User targetUser = userMapper.selectById(userMessage.getUserId());
                    if (targetUser != null) {
                        vo.setTargetUsername(targetUser.getUsername());
                        vo.setTargetEmail(targetUser.getEmail());
                    }
                }
            }
            return vo;
        });
    }

    /**
     * 发送消息
     */
    @Transactional(rollbackFor = Exception.class)
    public void sendMessage(MessageSendRequest request) {
        Message message = new Message();
        BeanUtil.copyProperties(request, message);
        message.setPublishTime(LocalDateTime.now());

        messageMapper.insert(message);
        List<Long> emailTargetUserIds = new ArrayList<>();
        LocalDateTime createdAt = LocalDateTime.now();

        if (request.getTargetType() == 1 && request.getTargetUserIds() != null && !request.getTargetUserIds().isEmpty()) {
            insertUserMessagesInBatch(request.getTargetUserIds(), message.getId(), createdAt);
            emailTargetUserIds.addAll(request.getTargetUserIds());
        }

        if (request.getTargetType() == 0) {
            appendBroadcastUsers(message.getId(), createdAt, emailTargetUserIds);
        }

        if (request.getSendEmail() != null && request.getSendEmail() == 1 && !emailTargetUserIds.isEmpty()) {
            dispatchEmailsAfterCommit(emailTargetUserIds, request.getTitle(), request.getContent());
        }
    }

    private void appendBroadcastUsers(Long messageId, LocalDateTime createdAt, List<Long> emailTargetUserIds) {
        long page = 1;
        while (true) {
            Page<User> pageParam = new Page<>(page, BROADCAST_USER_PAGE_SIZE, false);
            LambdaQueryWrapper<User> query = new LambdaQueryWrapper<User>()
                    .select(User::getId)
                    .orderByAsc(User::getId);
            IPage<User> userPage = userMapper.selectPage(pageParam, query);
            List<User> records = userPage.getRecords();
            if (records == null || records.isEmpty()) {
                break;
            }
            List<Long> userIds = records.stream().map(User::getId).toList();
            insertUserMessagesInBatch(userIds, messageId, createdAt);
            emailTargetUserIds.addAll(userIds);
            if (records.size() < BROADCAST_USER_PAGE_SIZE) {
                break;
            }
            page++;
        }
    }

    private void insertUserMessagesInBatch(List<Long> userIds, Long messageId, LocalDateTime createdAt) {
        if (userIds == null || userIds.isEmpty() || messageId == null) {
            return;
        }
        List<UserMessage> batch = new ArrayList<>(Math.min(userIds.size(), USER_MESSAGE_INSERT_BATCH_SIZE));
        for (Long userId : userIds) {
            if (userId == null) {
                continue;
            }
            UserMessage userMessage = new UserMessage();
            userMessage.setId(IdWorker.getId());
            userMessage.setUserId(userId);
            userMessage.setMessageId(messageId);
            userMessage.setIsRead(0);
            userMessage.setCreatedAt(createdAt);
            batch.add(userMessage);
            if (batch.size() >= USER_MESSAGE_INSERT_BATCH_SIZE) {
                userMessageMapper.insertBatch(batch);
                batch.clear();
            }
        }
        if (!batch.isEmpty()) {
            userMessageMapper.insertBatch(batch);
        }
    }

    private void dispatchEmailsAfterCommit(List<Long> userIds, String title, String content) {
        Runnable task = () -> notificationAsyncService.dispatchManualMessageEmails(userIds, title, content);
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
    
    /**
     * 删除消息
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteMessage(Long id) {
        messageMapper.deleteById(id);
        // 级联删除 user_message (数据库外键已设置 CASCADE)
    }
}
