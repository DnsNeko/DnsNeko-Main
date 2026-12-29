package com.dnsneko.backend.vo;

import lombok.Data;

@Data
public class SelfServiceVerificationTxtRecordVO {

    private String domain;

    private String rr;

    private String type;

    private String value;

    private String parentDomain;
}
