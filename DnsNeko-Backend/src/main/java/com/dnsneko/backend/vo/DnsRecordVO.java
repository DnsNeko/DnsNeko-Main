package com.dnsneko.backend.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * DNS记录VO
 */
@Data
public class DnsRecordVO {
    
    private Long id;
    
    private Long domainId;
    
    private String name;
    
    private String type;
    
    /** 是否为记录集 */
    private Boolean recordSet;
    
    /** 负载均衡模式：default / random / hashed */
    private String loadBalance;

    /** 健康检查开关 */
    private Boolean healthCheckEnabled;

    /** 健康检查端口 */
    private Integer healthCheckPort;
    
    private String value;
    
    private String line;
    
    private Integer ttl;
    
    private Integer priority;
    
    private String remark;
    
    private Integer status;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
