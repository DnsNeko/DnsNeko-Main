package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.dto.DnsRecordRequest;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.util.DnsDomainTypeUtil;
import com.dnsneko.backend.vo.DnsApiDomainDetailVO;
import com.dnsneko.backend.vo.DnsApiDomainListVO;
import com.dnsneko.backend.vo.DnsApiDomainPageVO;
import com.dnsneko.backend.vo.DnsApiDomainVO;
import com.dnsneko.backend.vo.DnsApiRecordPageVO;
import com.dnsneko.backend.vo.DnsRecordVO;
import com.dnsneko.backend.vo.DomainVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DnsApiService {

    private final DomainService domainService;
    private final DnsRecordService dnsRecordService;
    private final ExternalDomainService externalDomainService;
    private final ExternalDnsRecordService externalDnsRecordService;
    private final CacheManager cacheManager;

    public DnsApiDomainPageVO getDomains(Long userId, Integer page, Integer size, String keyword, Integer status, String domainType) {
        String scope = DnsDomainTypeUtil.normalizeListScope(domainType);
        String key = buildDomainListKey(userId, page, size, keyword, status, scope);
        Cache cache = cacheManager.getCache(RedisCacheConfig.DNS_API_DOMAIN_LIST_CACHE);
        if (cache != null) {
            DnsApiDomainPageVO cached = cache.get(key, DnsApiDomainPageVO.class);
            if (cached != null) {
                return cached;
            }
        }
        IPage<DomainVO> domains = domainService.getUserDomains(userId, page, size, keyword, status, scope);
        IPage<DnsApiDomainListVO> converted = domains.convert(this::toListVO);
        DnsApiDomainPageVO result = new DnsApiDomainPageVO();
        result.setDomains(converted.getRecords());
        result.setTotal(converted.getTotal());
        result.setSize(converted.getSize());
        result.setCurrent(converted.getCurrent());
        result.setPages(converted.getPages());
        if (cache != null) {
            cache.put(key, result);
        }
        return result;
    }

    public DnsApiDomainDetailVO getDomainDetail(Long userId, Long domainId, String domainType) {
        if (domainId == null || domainId <= 0) {
            throw new BusinessException(400, "域名id不正确");
        }
        String type = DnsDomainTypeUtil.normalizeOperationType(domainType);
        String key = buildDomainDetailKey(userId, domainId, type);
        Cache cache = cacheManager.getCache(RedisCacheConfig.DNS_API_DOMAIN_DETAIL_CACHE);
        if (cache != null) {
            DnsApiDomainDetailVO cached = cache.get(key, DnsApiDomainDetailVO.class);
            if (cached != null) {
                return cached;
            }
        }
        DomainVO domain = resolveDomain(userId, domainId, type);
        DnsApiDomainDetailVO vo = new DnsApiDomainDetailVO();
        vo.setDomain(toDetailVO(domain));
        if (cache != null) {
            cache.put(key, vo);
        }
        return vo;
    }

    public DnsApiRecordPageVO getRecords(Long userId, Long domainId, Integer page, Integer size,
                                         String type, String line, Integer status, String keyword, String domainType) {
        if (domainId == null || domainId <= 0) {
            throw new BusinessException(400, "域名id不正确");
        }
        String resolvedType = DnsDomainTypeUtil.normalizeOperationType(domainType);
        String key = buildRecordListKey(userId, domainId, resolvedType, page, size, type, line, status, keyword);
        Cache cache = cacheManager.getCache(RedisCacheConfig.DNS_API_RECORD_LIST_CACHE);
        if (cache != null) {
            DnsApiRecordPageVO cached = cache.get(key, DnsApiRecordPageVO.class);
            if (cached != null) {
                return cached;
            }
        }
        DomainVO domain = resolveDomain(userId, domainId, resolvedType);
        IPage<DnsRecordVO> records = DnsDomainTypeUtil.isExternal(resolvedType)
                ? externalDnsRecordService.getDnsList(userId, domainId, page, size, type, line, status, keyword)
                : dnsRecordService.getDnsList(userId, domainId, page, size, type, line, status, keyword);
        DnsApiRecordPageVO result = new DnsApiRecordPageVO();
        result.setDomainId(domain.getId());
        result.setDomain(domain.getDomain());
        result.setDomainType(resolvedType);
        result.setRecords(records.getRecords());
        result.setTotal(records.getTotal());
        result.setSize(records.getSize());
        result.setCurrent(records.getCurrent());
        result.setPages(records.getPages());
        if (cache != null) {
            cache.put(key, result);
        }
        return result;
    }

    public void addRecord(Long userId, Long domainId, DnsRecordRequest request, String domainType) {
        String type = DnsDomainTypeUtil.normalizeOperationType(domainType);
        resolveDomain(userId, domainId, type);
        request.setDomainId(domainId);
        if (DnsDomainTypeUtil.isExternal(type)) {
            request.setDomainType(DnsDomainTypeUtil.EXTERNAL);
            externalDnsRecordService.addDnsRecord(userId, request);
        } else {
            dnsRecordService.addDnsRecord(userId, request);
        }
    }

    public void updateRecord(Long userId, Long domainId, Long id, DnsRecordRequest request, String domainType) {
        String type = DnsDomainTypeUtil.normalizeOperationType(domainType);
        resolveDomain(userId, domainId, type);
        request.setDomainId(domainId);
        if (DnsDomainTypeUtil.isExternal(type)) {
            request.setDomainType(DnsDomainTypeUtil.EXTERNAL);
            externalDnsRecordService.updateDnsRecord(userId, id, request);
        } else {
            dnsRecordService.updateDnsRecord(userId, id, request);
        }
    }

    public void deleteRecord(Long userId, Long domainId, Long id, String domainType) {
        String type = DnsDomainTypeUtil.normalizeOperationType(domainType);
        resolveDomain(userId, domainId, type);
        if (DnsDomainTypeUtil.isExternal(type)) {
            externalDnsRecordService.deleteDnsRecordForDomain(userId, domainId, id);
        } else {
            dnsRecordService.deleteDnsRecordForDomain(userId, domainId, id);
        }
    }

    public void setStatus(Long userId, Long id, Integer status, String domainType) {
        String type = DnsDomainTypeUtil.normalizeOperationType(domainType);
        if (DnsDomainTypeUtil.isExternal(type)) {
            externalDnsRecordService.setDnsStatus(userId, id, status);
        } else {
            dnsRecordService.setDnsStatus(userId, id, status);
        }
    }

    public void batchSetStatus(Long userId, Long domainId, List<Long> ids, Integer status, String domainType) {
        String type = DnsDomainTypeUtil.normalizeOperationType(domainType);
        resolveDomain(userId, domainId, type);
        if (DnsDomainTypeUtil.isExternal(type)) {
            externalDnsRecordService.batchSetDnsStatus(userId, domainId, ids, status);
        } else {
            dnsRecordService.batchSetDnsStatus(userId, domainId, ids, status);
        }
    }

    public void batchDelete(Long userId, Long domainId, List<Long> ids, String domainType) {
        String type = DnsDomainTypeUtil.normalizeOperationType(domainType);
        resolveDomain(userId, domainId, type);
        if (DnsDomainTypeUtil.isExternal(type)) {
            externalDnsRecordService.batchDeleteDnsRecords(userId, domainId, ids);
        } else {
            dnsRecordService.batchDeleteDnsRecords(userId, domainId, ids);
        }
    }

    public void batchUpdateTtl(Long userId, Long domainId, List<Long> ids, Integer ttl, String domainType) {
        String type = DnsDomainTypeUtil.normalizeOperationType(domainType);
        resolveDomain(userId, domainId, type);
        if (DnsDomainTypeUtil.isExternal(type)) {
            externalDnsRecordService.batchUpdateTtl(userId, domainId, ids, ttl);
        } else {
            dnsRecordService.batchUpdateTtl(userId, domainId, ids, ttl);
        }
    }

    public void batchUpdateLine(Long userId, Long domainId, List<Long> ids, String line, String domainType) {
        String type = DnsDomainTypeUtil.normalizeOperationType(domainType);
        resolveDomain(userId, domainId, type);
        if (DnsDomainTypeUtil.isExternal(type)) {
            externalDnsRecordService.batchUpdateLine(userId, domainId, ids, line);
        } else {
            dnsRecordService.batchUpdateLine(userId, domainId, ids, line);
        }
    }

    private DomainVO resolveDomain(Long userId, Long domainId, String domainType) {
        if (DnsDomainTypeUtil.isExternal(domainType)) {
            return externalDomainService.getOwnedDomainVo(domainId, userId);
        }
        return domainService.getDomainDetail(domainId, userId);
    }

    private DnsApiDomainListVO toListVO(DomainVO source) {
        DnsApiDomainListVO vo = new DnsApiDomainListVO();
        vo.setId(source.getId());
        vo.setDomain(source.getDomain());
        vo.setStatus(source.getStatus());
        vo.setExpired(source.getExpired());
        vo.setExpireTime(source.getExpireTime());
        vo.setRecordCount(source.getRecordCount());
        vo.setDomainType(source.getDomainType() != null ? source.getDomainType() : DnsDomainTypeUtil.INTERNAL);
        vo.setNsStatus(source.getNsStatus());
        return vo;
    }

    private DnsApiDomainVO toDetailVO(DomainVO source) {
        DnsApiDomainVO vo = new DnsApiDomainVO();
        BeanUtils.copyProperties(source, vo);
        if (vo.getDomainType() == null) {
            vo.setDomainType(DnsDomainTypeUtil.INTERNAL);
        }
        return vo;
    }

    private String buildDomainListKey(Long userId, Integer page, Integer size, String keyword, Integer status, String scope) {
        return userId + ":" + scope + ":" + page + ":" + size + ":" + (keyword == null ? "" : keyword) + ":" + (status == null ? "" : status);
    }

    private String buildDomainDetailKey(Long userId, Long domainId, String domainType) {
        return userId + ":" + domainType + ":" + domainId;
    }

    private String buildRecordListKey(Long userId, Long domainId, String domainType, Integer page, Integer size,
                                      String type, String line, Integer status, String keyword) {
        return userId + ":" + domainType + ":" + domainId + ":" + page + ":" + size + ":"
                + (type == null ? "" : type) + ":" + (line == null ? "" : line) + ":"
                + (status == null ? "" : status) + ":" + (keyword == null ? "" : keyword);
    }
}
