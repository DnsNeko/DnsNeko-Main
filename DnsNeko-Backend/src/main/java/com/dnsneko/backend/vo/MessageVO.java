package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内消息VO
 */
@Data
public class MessageVO {
    
    private Long id;
    
    private String title;
    
    private String content;
    
    private String type;
    
    private Boolean read;
    
    private LocalDateTime createTime;
}
