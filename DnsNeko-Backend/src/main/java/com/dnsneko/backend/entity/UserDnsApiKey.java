package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_dns_api_key")
public class UserDnsApiKey {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private String keyPrefix;

    private String keyHash;

    private Integer enabled;

    private LocalDateTime lastUsedAt;

    private String lastUsedIp;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
