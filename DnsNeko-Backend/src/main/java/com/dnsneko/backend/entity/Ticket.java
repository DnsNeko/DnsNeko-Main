package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单 */
@Data
@TableName("ticket")
public class Ticket {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private String category;

    private String title;

    private String content;

    private Integer status;

    private Integer priority;

    private LocalDateTime lastReplyTime;

    private LocalDateTime closedTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
