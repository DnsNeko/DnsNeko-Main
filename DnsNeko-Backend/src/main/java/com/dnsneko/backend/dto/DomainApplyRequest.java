package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 域名申请请求
 */
@Data
public class DomainApplyRequest {

    @NotNull(message = "请选择域名后缀")
    private Long rootDomainId;

    @NotBlank(message = "请输入域名前缀")
    private String prefix;

    private String remark;
}
