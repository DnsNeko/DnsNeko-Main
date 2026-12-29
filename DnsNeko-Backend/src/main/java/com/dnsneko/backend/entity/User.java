package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体 */
@Data
@TableName("user")
public class User {
    
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    
    private String uid;
    
    private String username;
    
    private String email;
    
    private String password;
    
    private Integer status;
    
    private String banReason;
    
    private Integer twoFactorEnabled;
    
    private String twoFactorSecret;
    
    private LocalDateTime lastLoginTime;
    
    private String lastLoginIp;
    
    private String lastLoginLocation;
    
    private String registerIp;

    private Integer domainLimit;

    private Integer stars;

    private Integer starsSpent;

    private Integer selfServiceVerificationUnlocked;
    
    private LocalDateTime registerTime;

    private LocalDateTime lastEmailChangeTime;

    private String avatar;

    private Integer whoisPublic;

    private String whoisContactName;

    private String whoisContactCountry;

    private String whoisContactEmail;

    private String whoisContactLinks;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    
    @TableLogic
    private Integer deleted;
}
