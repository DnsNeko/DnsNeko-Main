package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 邀请记录实体
 */
@Data
@TableName("invite_record")
public class InviteRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long inviterId;

    private Long inviteeId;

    private String inviteeUsername;

    private Integer starsInviter;

    private Integer starsInvitee;

    private Long inviterTransactionId;

    private Long inviteeTransactionId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
