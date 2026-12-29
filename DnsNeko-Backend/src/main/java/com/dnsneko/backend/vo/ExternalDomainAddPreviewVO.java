package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.List;

@Data
public class ExternalDomainAddPreviewVO {

    private String domain;
    private String verifyHost;
    private String verifyValue;
    private List<String> expectedNs;
    private boolean requiresParentNs;
    private Integer verifyCooldownSeconds;
}
