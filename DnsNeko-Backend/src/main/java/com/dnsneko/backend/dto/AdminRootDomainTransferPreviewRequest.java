package com.dnsneko.backend.dto;

import lombok.Data;

@Data
public class AdminRootDomainTransferPreviewRequest {
    private Long rootDomainId;
    private Long targetAccountId;
}
