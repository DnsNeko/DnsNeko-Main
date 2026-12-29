package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("external_dns_record")
public class ExternalDnsRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long externalDomainId;

    private String recordType;

    private Integer recordMode;

    private String loadBalance;

    private Integer healthCheckEnabled;

    private Integer healthCheckPort;

    private String hostRecord;

    private String recordValue;

    private String line;

    private Integer ttl;

    private Integer priority;

    private String remark;

    private Integer status;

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
