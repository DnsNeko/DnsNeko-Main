package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TwoFactorEnableRequest {

    @NotBlank(message = "验证码不能为空")
    private String code;
}
