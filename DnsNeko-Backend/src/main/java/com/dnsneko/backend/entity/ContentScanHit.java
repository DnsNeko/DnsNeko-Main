package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("content_scan_hit")
public class ContentScanHit {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long scanRecordId;

    private String keyword;

    private String snippetContent;

    private String extendedContent;

    private Integer hitCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
