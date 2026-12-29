package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("abuse_report")
public class AbuseReport {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String domains;

    private String content;

    private String reporterEmail;

    private String reporterIp;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
