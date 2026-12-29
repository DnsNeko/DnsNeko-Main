package com.dnsneko.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * DNS记录请求
 */
@Data
public class DnsRecordRequest {

    @NotNull(message = "请选择域名")
    @Positive(message = "域名ID无效")
    private Long domainId;

    /** internal / external，默认 internal */
    private String domainType;

    @Size(max = 100, message = "主机记录长度不能超过100个字符")
    private String name;

    @NotBlank(message = "请选择记录类型")
    @Pattern(regexp = "^(?i)(A|AAAA|CNAME|MX|TXT|NS|SRV|CAA|LOC|HINFO|RP|SSHFP|TLSA|DS|OPENPGPKEY|CERT|NAPTR|AFSDB|DNAME|PTR|ALIAS|E-ALIAS)$", message = "不支持的记录类型")
    private String type;

    /** 0-单记录, 1-记录集（PowerDNS LUA 多值） */
    @Min(value = 0, message = "记录模式无效")
    @Max(value = 1, message = "记录模式无效")
    private Integer recordMode;

    /** default / random / hashed */
    @Pattern(regexp = "^(?i)(default|random|hashed|pickrandom|shuffle)?$", message = "不支持的负载均衡模式")
    private String loadBalance;

    /** 健康检查开关（记录集 A/AAAA） */
    @Min(value = 0, message = "健康检查开关无效")
    @Max(value = 1, message = "健康检查开关无效")
    private Integer healthCheckEnabled;

    @Min(value = 1, message = "健康检查端口必须大于0")
    @Max(value = 65535, message = "健康检查端口不能大于65535")
    private Integer healthCheckPort;

    @NotBlank(message = "请输入记录值")
    @Size(max = 2000, message = "记录值长度不能超过2000个字符")
    private String value;

    @Size(max = 50, message = "线路长度不能超过50个字符")
    private String line;

    @NotNull(message = "请选择TTL")
    @Min(value = 1, message = "TTL必须大于0")
    private Integer ttl;

    @Min(value = 0, message = "优先级不能小于0")
    @Max(value = 65535, message = "优先级不能大于65535")
    private Integer priority;

    @Size(max = 200, message = "备注长度不能超过200个字符")
    private String remark;
}
