package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户功能限制 */
@Data
@TableName("user_restriction")
public class UserRestriction {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private Integer restrictRegisterDomain;

    private Integer restrictTransferDomain;

    private Integer restrictSubmitTicket;

    private Integer restrictModifyDns;

    private Integer restrictAddDeleteDns;

    private Integer restrictModifyProfile;

    private String adminNote;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
