package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminProfileVO {

    private Long id;

    private String username;

    private String email;

    private Integer role;

    private Integer status;

    private Integer twoFactorEnabled;

    private LocalDateTime lastLoginTime;

    private String lastLoginIp;

    private LocalDateTime createdAt;
}
