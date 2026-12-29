package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台消息列表VO
 */
@Data
public class AdminMessageVO {
    private Long id;
    private String title;
    private String content;
    private String type;
    private Integer targetType;
    private String targetUsername;
    private String targetEmail;
    private LocalDateTime publishTime;
    private LocalDateTime createdAt;
}
