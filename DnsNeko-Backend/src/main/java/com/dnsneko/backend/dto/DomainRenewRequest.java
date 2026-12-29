package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 域名续期请求
 */
@Data
public class DomainRenewRequest {

    @NotNull(message = "续期年限不能为空")
    private Integer years;
}
