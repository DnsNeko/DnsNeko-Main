package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("external_domain")
public class ExternalDomain {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private String domain;

    private Integer status;

    private Integer nsStatus;

    private String userRemark;

    private String notice;

    private Integer lastContentCheckResult;

    private Integer nsEverValid;

    private Integer dnssecEnabled;

    @TableField("remind_12h_sent")
    private Integer remind12hSent;

    private LocalDateTime nsLastRemindAt;

    private LocalDateTime verifiedAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
