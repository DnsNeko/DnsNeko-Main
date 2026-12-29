package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 域名状态变更请求
 */
@Data
public class DomainStatusRequest {

    @NotNull(message = "状态不能为空")
    private Integer status; // 1-正常, 2-禁止操作, 3-冻结, 4-封禁

    private String notice; // 提示信息/原因
}
