package com.dnsneko.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class AbuseReportSubmitRequest {

    @NotEmpty(message = "请至少填写一个举报域名")
    private List<@NotBlank(message = "举报域名不能为空") String> domains;

    @NotBlank(message = "举报内容不能为空")
    @Size(max = 500, message = "举报内容不能超过500字")
    private String content;

    @NotBlank(message = "举报人邮箱不能为空")
    @Email(message = "举报人邮箱格式不正确")
    private String email;

    @NotBlank(message = "验证码不能为空")
    private String emailCode;
}
