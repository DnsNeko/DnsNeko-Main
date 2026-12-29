package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 子域名表
 */
@Data
@TableName("subdomain")
public class Subdomain {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private Long rootDomainId;

    private String subdomain;

    private String fullDomain;

    private Integer status;

    private String applyReason;

    private String userRemark;

    private String notice;

    private LocalDateTime expireTime;

    private Integer lastContentCheckResult;

    private LocalDateTime registerTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
