package com.dnsneko.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 测试邮件发送请求
 */
@Data
public class EmailTestRequest {

    @NotBlank(message = "测试邮箱不能为空")
    @Email(message = "测试邮箱格式不正确")
    private String email;
}
