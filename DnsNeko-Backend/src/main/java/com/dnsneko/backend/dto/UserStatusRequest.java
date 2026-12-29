package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 用户状态变更请求
 */
@Data
public class UserStatusRequest {

    @NotNull(message = "状态不能为空")
    private Integer status; // 0-正常, 1-冻结, 2-封禁

    private String banReason; // 原因

    private Integer domainLimit;

    private Integer restrictRegisterDomain;

    private Integer restrictTransferDomain;

    private Integer restrictSubmitTicket;

    private Integer restrictDnsOperation;

    private Integer restrictModifyProfile;

    private String adminNote;
}
