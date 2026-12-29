package com.dnsneko.backend.dto;

import lombok.Data;

@Data
public class TwoFactorDisableRequest {

    private String emailCode;

    private String otpCode;
}
