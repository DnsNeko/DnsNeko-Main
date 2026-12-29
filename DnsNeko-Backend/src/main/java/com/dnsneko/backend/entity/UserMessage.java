package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户消息关联 */
@Data
@TableName("user_message")
public class UserMessage {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private Long messageId;

    private Integer isRead;

    private LocalDateTime readTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
