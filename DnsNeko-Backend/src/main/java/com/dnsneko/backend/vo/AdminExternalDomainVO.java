package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminExternalDomainVO {

    private Long id;
    private Long userId;
    private String username;
    private String email;
    private String domain;
    private Integer status;
    private Integer nsStatus;
    private String notice;
    private String userRemark;
    private LocalDateTime createdAt;
    private Integer recordCount;
}
