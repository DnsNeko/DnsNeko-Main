package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ExternalDomainDeleteRequest {

    @NotBlank(message = "请输入完整域名确认删除")
    private String confirmDomain;
}
