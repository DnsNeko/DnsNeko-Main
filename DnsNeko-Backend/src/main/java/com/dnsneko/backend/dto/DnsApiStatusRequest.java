package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DnsApiStatusRequest {

    @NotNull(message = "状态不能为空")
    private Boolean enabled;
}
