package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DomainTransferTargetRequest {

    @NotBlank(message = "目标用户名/邮箱不能为空")
    private String keyword;
}
