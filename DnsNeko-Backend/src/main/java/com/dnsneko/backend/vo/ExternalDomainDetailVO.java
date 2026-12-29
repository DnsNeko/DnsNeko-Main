package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ExternalDomainDetailVO {

    private Long id;
    private String domain;
    private Integer status;
    private Integer nsStatus;
    private String nsStatusText;
    private String userRemark;
    private String notice;
    private LocalDateTime createTime;
    private List<String> expectedNs;
    private Integer nsRefreshCooldownSeconds;
    private Integer dnssecEnabled;
}
