package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 推广作品提交实体
 */
@Data
@TableName("promotion_submission")
public class PromotionSubmission {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private String workUrl;

    /** 0-待审核, 1-已通过, 2-已拒绝 */
    private Integer status;

    private Integer starsAwarded;

    private String rejectReason;

    private Long transactionId;

    private Long reviewedBy;

    private LocalDateTime reviewedAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
