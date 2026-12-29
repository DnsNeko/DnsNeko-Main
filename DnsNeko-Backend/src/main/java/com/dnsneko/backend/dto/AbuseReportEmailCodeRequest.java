package com.dnsneko.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AbuseReportEmailCodeRequest {

    @NotBlank(message = "举报人邮箱不能为空")
    @Email(message = "举报人邮箱格式不正确")
    private String email;
}
