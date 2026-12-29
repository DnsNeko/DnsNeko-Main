package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ExternalDomainDnssecToggleRequest {

    @NotNull(message = "请指定 DNSSEC 开关状态")
    private Boolean enabled;
}
