package com.dnsneko.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 管理员手动添加域名请求
 */
@Data
public class AdminAddDomainRequest {

    @NotNull(message = "请选择根域名")
    private Long rootDomainId;

    @NotBlank(message = "前缀不能为空")
    private String prefix;

    @NotBlank(message = "用户UID不能为空")
    private String uid;

    @NotNull(message = "请设置注册时长(年)")
    @Min(value = 1, message = "注册时长不能少于1年")
    private Integer durationYears;
}
