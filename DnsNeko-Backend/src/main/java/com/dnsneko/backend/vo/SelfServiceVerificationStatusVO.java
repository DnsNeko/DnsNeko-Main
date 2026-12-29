package com.dnsneko.backend.vo;

import lombok.Data;

@Data
public class SelfServiceVerificationStatusVO {

    private Boolean featureEnabled;

    private Boolean unlocked;
}
