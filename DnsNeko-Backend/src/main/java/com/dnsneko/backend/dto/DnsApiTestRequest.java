package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DnsApiTestRequest {

    @NotBlank(message = "用户名不能为空")
    private String username;

    @NotBlank(message = "API Key不能为空")
    private String apiKey;
}
