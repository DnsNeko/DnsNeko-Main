package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 域名审核请求
 */
@Data
public class DomainAuditRequest {

    @NotNull(message = "请选择审核结果")
    private Integer status; // 1-通过, 2-拒绝

    private String rejectReason; // 拒绝原因

    private String adminNote; // 管理员备注
}
