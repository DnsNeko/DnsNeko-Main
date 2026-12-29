package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单列表VO
 */
@Data
public class TicketVO {
    
    private Long id;
    
    private String title;
    
    private String category;
    
    private Integer status;
    
    private Integer priority;
    
    private LocalDateTime lastReplyTime;
    
    private LocalDateTime createTime;

    private String username; // 提交人(管理员可见)

    private String avatar;
}
