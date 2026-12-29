package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Stars 交易记录实体
 */
@Data
@TableName("star_transaction")
public class StarTransaction {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    /** 1-增加, 2-扣除, 3-其他(待审核/未通过) */
    private Integer transactionType;

    /** 0-待审核, 1-已完成, 2-未通过 */
    private Integer status;

    private Integer amount;

    private String title;

    private String description;

    private String refType;

    private Long refId;

    private String rejectReason;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
