package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("domain_transfer_item")
public class DomainTransferItem {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long transferId;

    private Long subdomainId;

    private String fullDomain;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
