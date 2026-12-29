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
@TableName("dns_location_stat")
public class DnsLocationStat {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long taskId;

    private String locationKey;

    private String country;

    private String province;

    private String city;

    private String district;

    private String isp;

    private String locationLabel;

    private BigDecimal longitude;

    private BigDecimal latitude;

    private Integer ipCount;

    private Integer domainCount;

    private String domainSamples;

    private Integer websiteRecordCount;

    private Integer mailRecordCount;

    private Integer txtRecordCount;

    private Integer nsRecordCount;

    private Integer otherRecordCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
