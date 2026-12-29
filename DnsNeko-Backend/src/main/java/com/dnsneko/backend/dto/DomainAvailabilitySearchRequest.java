package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DomainAvailabilitySearchRequest {

    @NotBlank(message = "域名前缀不能为空")
    @Size(max = 63, message = "域名前缀不能超过63个字符")
    private String prefix;

    private String language;
}
