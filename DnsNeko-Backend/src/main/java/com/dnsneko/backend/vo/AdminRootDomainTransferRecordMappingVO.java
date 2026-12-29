package com.dnsneko.backend.vo;

import lombok.Data;

@Data
public class AdminRootDomainTransferRecordMappingVO {
    private Long recordId;
    private Long subdomainId;
    private String fullDomain;
    private String rr;
    private String oldUpstreamRecordId;
    private String newUpstreamRecordId;
}
