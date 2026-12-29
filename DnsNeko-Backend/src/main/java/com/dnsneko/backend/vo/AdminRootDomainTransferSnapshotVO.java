package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AdminRootDomainTransferSnapshotVO {
    private Integer step;
    private Long rootDomainId;
    private String rootDomain;
    private Long sourceAccountId;
    private String sourceAccountName;
    private Long targetAccountId;
    private String targetAccountName;
    private Boolean targetDomainExists;
    private Boolean targetDomainCreated;
    private Long subdomainCount;
    private Long dnsRecordCount;
    private Long successCount;
    private Long failedCount;
    private List<AdminRootDomainTransferFailureVO> failures = new ArrayList<>();
    private List<AdminRootDomainTransferRecordMappingVO> recordMappings = new ArrayList<>();
}
