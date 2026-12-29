package com.dnsneko.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class PurchaseDomainRenewRequest {

    @NotEmpty(message = "请选择至少一个域名")
    @Size(max = 30, message = "单次最多续期30个域名")
    private List<Long> domainIds;

    @NotNull(message = "续期时长不能为空")
    @Min(value = 1, message = "续期时长至少为1年")
    @Max(value = 10, message = "续期时长最多为10年")
    private Integer years;
}
