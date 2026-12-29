package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户登录日志 */
@Data
@TableName("login_log")
public class LoginLog {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Integer userType;

    private Long userId;

    private String username;

    private Integer loginResult;

    private String failReason;

    private String loginIp;

    private String loginLocation;

    private String userAgent;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime loginTime;
}
