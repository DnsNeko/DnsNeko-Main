package com.dnsneko.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TwoFactorSetupVO {

    private String secret;

    private String otpAuthUrl;
}
