package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 推广作品提交 VO
 */
@Data
public class PromotionSubmissionVO {

    private Long id;

    private Long userId;

    private String username;

    private String workUrl;

    private Integer status;

    private Integer starsAwarded;

    private String rejectReason;

    private Long transactionId;

    private LocalDateTime createdAt;

    private LocalDateTime reviewedAt;
}
