package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminSubdomainTransferPreviewRequest {

    @NotNull(message = "域名ID不能为空")
    private Long subdomainId;

    @NotBlank(message = "目标用户UID不能为空")
    private String targetUid;
}
