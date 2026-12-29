package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 域名审核记录 */
@Data
@TableName("domain_audit")
public class DomainAudit {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long subdomainId;

    private Integer status; // 1-通过, 2-拒绝

    private Long adminId;

    private String rejectReason;

    private String adminNote;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime auditTime;
}
