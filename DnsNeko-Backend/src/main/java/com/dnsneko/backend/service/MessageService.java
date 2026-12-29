package com.dnsneko.backend.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.entity.Message;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.entity.UserMessage;
import com.dnsneko.backend.mapper.MessageMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.mapper.UserMessageMapper;
import com.dnsneko.backend.vo.MessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 消息服务类
 */
@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageMapper messageMapper;
    private final MailService mailService;
    private final UserMapper userMapper;
    private final UserMessageMapper userMessageMapper;

    /**
     * 获取用户消息列表
     */
    public IPage<MessageVO> getUserMessages(Long userId, Integer page, Integer size, Boolean read) {
        Page<UserMessage> userMsgPage = new Page<>(page, size);
        LambdaQueryWrapper<UserMessage> query = new LambdaQueryWrapper<>();
        query.eq(UserMessage::getUserId, userId);
        User user = userId == null ? null : userMapper.selectById(userId);
        
        if (read != null) {
            query.eq(UserMessage::getIsRead, read ? 1 : 0);
        }
        
        query.orderByDesc(UserMessage::getId);
        
        IPage<UserMessage> userMsgResult = userMessageMapper.selectPage(userMsgPage, query);
        
        return userMsgResult.convert(item -> {
            MessageVO vo = new MessageVO();
            Message msg = messageMapper.selectById(item.getMessageId());
            if (msg != null) {
                vo.setId(item.getId()); // 注意：这里返回的是关联ID，方便标记已读操作
                vo.setTitle(msg.getTitle());
                vo.setContent(user == null ? msg.getContent() : appendUsername(msg.getContent(), user.getUsername()));
                vo.setType(msg.getType());
                vo.setCreateTime(msg.getPublishTime());
            }
            vo.setRead(item.getIsRead() == 1);
            return vo;
        });
    }

    private String appendUsername(String content, String username) {
        return mailService.formatContentWithUsername(content, username);
    }

    /**
     * 标记消息为已读
     */
    public void markRead(Long userId, Long id) {
        UserMessage userMessage = userMessageMapper.selectById(id);
        if (userMessage == null || !userMessage.getUserId().equals(userId)) {
            // 可能是直接传的 messageId，尝试查找关联记录
            // 但根据上面列表返回的是关联ID，这里应该就是关联ID
            return; 
        }
        
        userMessage.setIsRead(1);
        userMessage.setReadTime(LocalDateTime.now());
        userMessageMapper.updateById(userMessage);
    }

    /**
     * 标记所有为已读
     */
    public void markAllRead(Long userId) {
        LambdaQueryWrapper<UserMessage> query = new LambdaQueryWrapper<>();
        query.eq(UserMessage::getUserId, userId)
             .eq(UserMessage::getIsRead, 0);
        
        UserMessage update = new UserMessage();
        update.setIsRead(1);
        update.setReadTime(LocalDateTime.now());
        
        userMessageMapper.update(update, query);
    }
}
