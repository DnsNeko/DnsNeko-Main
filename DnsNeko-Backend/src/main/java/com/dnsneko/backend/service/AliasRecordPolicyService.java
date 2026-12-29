package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.dto.DnsRecordRequest;
import com.dnsneko.backend.entity.DnsRecord;
import com.dnsneko.backend.entity.ExternalDnsRecord;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.DnsRecordMapper;
import com.dnsneko.backend.mapper.ExternalDnsRecordMapper;
import com.dnsneko.backend.util.DnsRecordValidationUtil;
import com.dnsneko.backend.util.EAliasUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * ALIAS / E-ALIAS 记录策略：开关、每域名条数上限、同主机互斥。
 */
@Service
@RequiredArgsConstructor
public class AliasRecordPolicyService {

    private final SystemConfigService systemConfigService;
    private final DnsRecordMapper dnsRecordMapper;
    private final ExternalDnsRecordMapper externalDnsRecordMapper;

    public void validateInternal(DnsRecordRequest request, Long excludeRecordId, Long subdomainId) {
        String existingType = null;
        if (excludeRecordId != null) {
            DnsRecord existing = dnsRecordMapper.selectById(excludeRecordId);
            if (existing != null) {
                existingType = existing.getRecordType();
            }
        }
        validatePolicy(request, existingType);
        validateAliasFamilyExclusivityInternal(request, excludeRecordId, subdomainId);
        validateDomainAliasLimitInternal(request, existingType, subdomainId);
    }

    public void validateExternal(DnsRecordRequest request, Long excludeRecordId, Long externalDomainId) {
        String existingType = null;
        if (excludeRecordId != null) {
            ExternalDnsRecord existing = externalDnsRecordMapper.selectById(excludeRecordId);
            if (existing != null) {
                existingType = existing.getRecordType();
            }
        }
        validatePolicy(request, existingType);
        validateAliasFamilyExclusivityExternal(request, excludeRecordId, externalDomainId);
        validateDomainAliasLimitExternal(request, existingType, externalDomainId);
    }

    private void validatePolicy(DnsRecordRequest request, String existingRecordType) {
        String requestType = request.getType();
        if (!EAliasUtil.isAliasFamilyType(requestType)) {
            return;
        }
        if (!isNewOrConversionToAliasFamily(requestType, existingRecordType)) {
            return;
        }
        if (EAliasUtil.isEAliasType(requestType) && !systemConfigService.isEAliasEnabled()) {
            throw BusinessException.keyed(400, "alias.ealias.disabled");
        }
        if (EAliasUtil.isAliasType(requestType) && !systemConfigService.isAliasEnabled()) {
            throw BusinessException.keyed(400, "alias.disabled");
        }
    }

    private void validateDomainAliasLimitInternal(DnsRecordRequest request, String existingRecordType, Long subdomainId) {
        if (!shouldCheckDomainLimit(request.getType(), existingRecordType)) {
            return;
        }
        int limit = systemConfigService.getAliasFamilyPerDomainLimit();
        if (limit <= 0) {
            return;
        }
        long count = dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, subdomainId)
                .in(DnsRecord::getRecordType, EAliasUtil.aliasFamilyTypes())
                .eq(DnsRecord::getDeleted, 0));
        if (count >= limit) {
            throw BusinessException.keyed(400, "alias.limit_reached", limit);
        }
    }

    private void validateDomainAliasLimitExternal(DnsRecordRequest request, String existingRecordType, Long externalDomainId) {
        if (!shouldCheckDomainLimit(request.getType(), existingRecordType)) {
            return;
        }
        int limit = systemConfigService.getAliasFamilyPerDomainLimit();
        if (limit <= 0) {
            return;
        }
        long count = externalDnsRecordMapper.selectCount(new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, externalDomainId)
                .in(ExternalDnsRecord::getRecordType, EAliasUtil.aliasFamilyTypes())
                .eq(ExternalDnsRecord::getDeleted, 0));
        if (count >= limit) {
            throw BusinessException.keyed(400, "alias.limit_reached", limit);
        }
    }

    private void validateAliasFamilyExclusivityInternal(DnsRecordRequest request, Long excludeRecordId, Long subdomainId) {
        if (!EAliasUtil.isAliasFamilyType(request.getType())) {
            return;
        }
        long conflict = dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, subdomainId)
                .eq(DnsRecord::getHostRecord, request.getName())
                .eq(DnsRecord::getLine, request.getLine())
                .in(DnsRecord::getRecordType, EAliasUtil.aliasFamilyTypes())
                .eq(DnsRecord::getDeleted, 0)
                .ne(excludeRecordId != null, DnsRecord::getId, excludeRecordId));
        DnsRecordValidationUtil.assertAliasFamilyAvailable(request.getType(), conflict);
    }

    private void validateAliasFamilyExclusivityExternal(DnsRecordRequest request, Long excludeRecordId, Long externalDomainId) {
        if (!EAliasUtil.isAliasFamilyType(request.getType())) {
            return;
        }
        long conflict = externalDnsRecordMapper.selectCount(new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, externalDomainId)
                .eq(ExternalDnsRecord::getHostRecord, request.getName())
                .eq(ExternalDnsRecord::getLine, request.getLine())
                .in(ExternalDnsRecord::getRecordType, EAliasUtil.aliasFamilyTypes())
                .eq(ExternalDnsRecord::getDeleted, 0)
                .ne(excludeRecordId != null, ExternalDnsRecord::getId, excludeRecordId));
        DnsRecordValidationUtil.assertAliasFamilyAvailable(request.getType(), conflict);
    }

    private boolean isNewOrConversionToAliasFamily(String requestType, String existingRecordType) {
        if (!EAliasUtil.isAliasFamilyType(requestType)) {
            return false;
        }
        return existingRecordType == null || !EAliasUtil.isAliasFamilyType(existingRecordType);
    }

    private boolean shouldCheckDomainLimit(String requestType, String existingRecordType) {
        return isNewOrConversionToAliasFamily(requestType, existingRecordType);
    }
}
