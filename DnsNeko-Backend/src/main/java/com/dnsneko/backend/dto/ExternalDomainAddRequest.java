package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ExternalDomainAddRequest {

    @NotBlank(message = "域名不能为空")
    private String domain;
}
