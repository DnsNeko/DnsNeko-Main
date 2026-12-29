package com.dnsneko.backend.vo;

import lombok.Data;

@Data
public class AdminRootDomainTransferFailureVO {
    private Long recordId;
    private String fullDomain;
    private String rr;
    private String type;
    private String line;
    private String value;
    private String reason;
}
