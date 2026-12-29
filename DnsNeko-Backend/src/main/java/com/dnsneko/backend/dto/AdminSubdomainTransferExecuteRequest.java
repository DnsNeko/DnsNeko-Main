package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminSubdomainTransferExecuteRequest {

    @NotNull(message = "域名ID不能为空")
    private Long subdomainId;

    @NotBlank(message = "目标用户UID不能为空")
    private String targetUid;

    /** 是否通知转出/转入用户，默认 true */
    private Boolean notifyUsers = true;
}
