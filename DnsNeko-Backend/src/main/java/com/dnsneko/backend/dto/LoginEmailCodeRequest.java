package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginEmailCodeRequest {

    @NotBlank(message = "用户名/邮箱不能为空")
    private String account;

    private String password;
}
