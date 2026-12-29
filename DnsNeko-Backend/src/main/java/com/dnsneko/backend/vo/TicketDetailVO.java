package com.dnsneko.backend.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 工单详情VO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TicketDetailVO extends TicketVO {
    
    private String content;
    
    private String username; // 提交人用户名
    
    private List<TicketReplyVO> replies;
}
