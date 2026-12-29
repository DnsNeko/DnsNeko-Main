package com.dnsneko.backend.dto;

import lombok.Data;

@Data
public class AdminRootDomainTransferFinalizeRequest {
    private Long rootDomainId;
    private String action;
}
