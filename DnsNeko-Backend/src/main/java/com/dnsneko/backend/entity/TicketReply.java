package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单回复 */
@Data
@TableName("ticket_reply")
public class TicketReply {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long ticketId;

    private Long userId;

    private Long adminId;

    private String content;

    private Integer isInternal;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
