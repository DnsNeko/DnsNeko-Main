package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * DNS记录 */
@Data
@TableName("dns_record")
public class DnsRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long subdomainId;

    private String recordType;

    /** 0-单记录, 1-记录集 */
    private Integer recordMode;

    /** default / random / hashed，仅记录集有效 */
    private String loadBalance;

    /** 0-关闭, 1-开启 */
    private Integer healthCheckEnabled;

    private Integer healthCheckPort;

    private String hostRecord;

    private String recordValue;

    private String line;

    private Integer ttl;

    private Integer priority;

    private String remark;

    private Integer status; // 0: 禁用, 1: 启用

    private Integer syncStatus;

    private String syncError;

    private String upstreamRecordId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
