package com.dnsneko.backend.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 域名审核列表VO
 */
@Data
public class DomainAuditVO {
    private Long id;
    private Long userId;
    private String username;
    private String email;
    /** 申请用户的管理员备注（来自 user_restriction.admin_note） */
    private String adminNote;
    private String domain; // 完整域名
    private String applyReason;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime registerTime;
    
    private Integer status;

    /** 注册层级：0-免费, 1-高级 */
    private Integer registerTier;
}
