package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单回复VO
 */
@Data
public class TicketReplyVO {
    
    private Long id;
    
    private Long userId;
    
    private String username;
    
    private Integer userType; // 0: 用户, 1: 管理员

    private String avatar;
    
    private String content;
    
    private LocalDateTime createTime;
}
