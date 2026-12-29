package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("dns_provider_account")
public class DnsProviderAccount {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String name;

    private String provider; // e.g., "aliyun"

    private String accessKey;

    private String secretKey;

    private String remark;

    private Integer domainCount; // Cached domain count

    private Integer status; // 0: Normal, 1: Error/Auth Failed

    @TableField(exist = false)
    private Long rootDomainCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
