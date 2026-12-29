package com.dnsneko.backend.dto;

import lombok.Data;

@Data
public class AdminRootDomainTransferExecuteRequest {
    private Long rootDomainId;
    private Long targetAccountId;
}
