package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.entity.DnsRecord;
import com.dnsneko.backend.entity.ExternalDnsRecord;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.DnsRecordMapper;
import com.dnsneko.backend.mapper.ExternalDnsRecordMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.vo.DsDelegationCheckVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DsDelegationCheckService {

    private final DnsRecordMapper dnsRecordMapper;
    private final ExternalDnsRecordMapper externalDnsRecordMapper;
    private final SubdomainMapper subdomainMapper;
    private final ExternalDomainService externalDomainService;

    public DsDelegationCheckVO checkForUser(Long userId, Long domainId, String domainType, String hostRecord) {
        if (isExternal(domainType)) {
            externalDomainService.getOwnedDomain(domainId, userId);
            return buildResult(countExternalNs(domainId, hostRecord));
        }
        assertSubdomainOwned(userId, domainId);
        return buildResult(countInternalNs(domainId, hostRecord));
    }

    public DsDelegationCheckVO checkForAdmin(Long domainId, String domainType, String hostRecord) {
        if (isExternal(domainType)) {
            externalDomainService.getById(domainId);
            return buildResult(countExternalNs(domainId, hostRecord));
        }
        assertSubdomainExists(domainId);
        return buildResult(countInternalNs(domainId, hostRecord));
    }

    private long countInternalNs(Long domainId, String hostRecord) {
        return dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, domainId)
                .eq(DnsRecord::getHostRecord, normalizeHostRecord(hostRecord))
                .eq(DnsRecord::getRecordType, "NS")
                .eq(DnsRecord::getStatus, 1)
                .eq(DnsRecord::getDeleted, 0));
    }

    private long countExternalNs(Long domainId, String hostRecord) {
        return externalDnsRecordMapper.selectCount(new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, domainId)
                .eq(ExternalDnsRecord::getHostRecord, normalizeHostRecord(hostRecord))
                .eq(ExternalDnsRecord::getRecordType, "NS")
                .eq(ExternalDnsRecord::getStatus, 1)
                .eq(ExternalDnsRecord::getDeleted, 0));
    }

    private DsDelegationCheckVO buildResult(long count) {
        DsDelegationCheckVO vo = new DsDelegationCheckVO();
        vo.setHasNs(count > 0);
        vo.setNsCount(count);
        return vo;
    }

    private void assertSubdomainExists(Long domainId) {
        Subdomain subdomain = subdomainMapper.selectById(domainId);
        if (subdomain == null) {
            throw new BusinessException(404, "域名不存在");
        }
    }

    private void assertSubdomainOwned(Long userId, Long domainId) {
        Subdomain subdomain = subdomainMapper.selectById(domainId);
        if (subdomain == null) {
            throw new BusinessException(404, "域名不存在");
        }
        if (!subdomain.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该域名");
        }
    }

    private String normalizeHostRecord(String hostRecord) {
        if (hostRecord == null || hostRecord.trim().isEmpty()) {
            return "@";
        }
        return hostRecord.trim();
    }

    private boolean isExternal(String domainType) {
        return "external".equalsIgnoreCase(domainType);
    }
}
