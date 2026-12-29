package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("e_alias_update_task")
public class EAliasUpdateTask {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** internal / external */
    private String domainType;

    private Long dnsRecordId;

    private String zoneName;

    private String hostRecord;

    private String upstreamRr;

    private String fullName;

    private String targetDomain;

    private String resolvedIpv4;

    private String resolvedIpv6;

    private Long upstreamAccountId;

    private String upstreamRecordId;

    private Integer ttl;

    /** 0-禁用, 1-启用 */
    private Integer status;

    private LocalDateTime lastUpdateAt;

    private String lastError;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
