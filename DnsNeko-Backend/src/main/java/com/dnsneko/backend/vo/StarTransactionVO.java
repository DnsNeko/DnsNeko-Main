package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * Stars 交易记录 VO
 */
@Data
public class StarTransactionVO {

    private Long id;

    private Long userId;

    private String username;

    private Integer transactionType;

    private Integer status;

    private Integer amount;

    /** pending | rejected | increase | decrease */
    private String amountDisplay;

    private String title;

    private String description;

    private String refType;

    private String rejectReason;

    private String workUrl;

    private LocalDateTime createdAt;
}
