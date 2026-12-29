package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ShopRenewableDomainVO {

    private Long id;

    private String domain;

    private Integer status;

    private LocalDateTime expireTime;
}
