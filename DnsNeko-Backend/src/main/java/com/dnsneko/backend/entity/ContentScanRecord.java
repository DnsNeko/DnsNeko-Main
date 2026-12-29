package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("content_scan_record")
public class ContentScanRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long subdomainId;

    private Long userId;

    private String fullDomain;

    private String scanUrl;

    private Integer httpStatus;

    private Integer scanResult;

    private Integer keywordHitCount;

    private Integer pageCount;

    private Long trafficBytes;

    private String pageTitle;

    private String plainTextContent;

    private String errorMessage;

    private Integer handled;

    private Long handledAdminId;

    private LocalDateTime handledAt;

    private LocalDateTime scanTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
