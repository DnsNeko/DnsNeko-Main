package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("content_review_task")
public class ContentReviewTask {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long subdomainId;

    private Integer nsTask;

    private Integer taskStatus;

    private Integer taskSource;

    private Integer priority;

    private Integer retryCount;

    private String targetPrefixes;

    private String currentUrl;

    private Integer scannedPages;

    private Long scannedBytes;

    private LocalDateTime queuedAt;

    private LocalDateTime startedAt;

    private LocalDateTime finishedAt;

    private LocalDateTime nextScanAt;

    private String lastError;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
