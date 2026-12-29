package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("dns_location_refresh_task")
public class DnsLocationRefreshTask {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Integer triggerType;

    private Integer status;

    private LocalDateTime startedAt;

    private LocalDateTime finishedAt;

    private LocalDateTime lastSuccessAt;

    private LocalDateTime nextRunAt;

    private Integer totalRecords;

    private Integer resolvedIps;

    private Integer locationCount;

    private Integer processedRecords;

    private BigDecimal progressPercent;

    private String message;

    private String errorMessage;

    private String logText;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
