package com.dnsneko.backend.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.constant.DomainStatusConstants;
import com.dnsneko.backend.constant.ExternalDomainNsStatusConstants;
import com.dnsneko.backend.dto.ExternalDomainAddRequest;
import com.dnsneko.backend.dto.UpdateRemarkRequest;
import com.dnsneko.backend.entity.ExternalDnsRecord;
import com.dnsneko.backend.entity.ExternalDomain;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.ExternalDnsRecordMapper;
import com.dnsneko.backend.mapper.ExternalDomainMapper;
import com.dnsneko.backend.mapper.RootDomainMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.util.DnsLookupUtil;
import com.dnsneko.backend.util.ExternalDomainNameUtil;
import com.dnsneko.backend.util.ExternalDomainVerifyUtil;
import com.dnsneko.backend.vo.DomainVO;
import com.dnsneko.backend.vo.ExternalDomainAddPreviewVO;
import com.dnsneko.backend.vo.ExternalDomainDetailVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalDomainService {

    private static final int RECOVERY_TXT_COOLDOWN_SECONDS = 60;
    private static final String RECOVERY_TXT_COOLDOWN_KEY_PREFIX = "external-domain:recovery-txt:";

    private final ExternalDomainMapper externalDomainMapper;
    private final ExternalDnsRecordMapper externalDnsRecordMapper;
    private final RootDomainMapper rootDomainMapper;
    private final SubdomainMapper subdomainMapper;
    private final UserMapper userMapper;
    private final SystemConfigService systemConfigService;
    private final ExternalDomainSyncService externalDomainSyncService;
    private final ExternalDomainNsService externalDomainNsService;
    private final ExternalDomainDnsLookupService externalDomainDnsLookupService;
    private final UserRestrictionService userRestrictionService;
    private final NotificationService notificationService;
    private final DnsApiCacheService dnsApiCacheService;
    private final ExternalDomainCacheService externalDomainCacheService;
    private final SecurityThrottleService securityThrottleService;
    private final ExternalDomainDnssecCacheService externalDomainDnssecCacheService;

    public ExternalDomainAddPreviewVO getRecoveryPreview(Long userId, String domain) {
        String normalized = ExternalDomainNameUtil.normalizeDomain(domain);
        String username = requireUsername(userId);
        ExternalDomainAddPreviewVO vo = new ExternalDomainAddPreviewVO();
        vo.setDomain(normalized);
        vo.setVerifyHost(ExternalDomainNameUtil.buildVerifyHostFqdn(normalized));
        vo.setVerifyValue(ExternalDomainVerifyUtil.computeVerifyValue(normalized, username));
        vo.setVerifyCooldownSeconds(getRecoveryTxtCooldownSeconds(normalized));
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public void addDomain(Long userId, ExternalDomainAddRequest request) {
        userRestrictionService.assertCanApplyDomain(userId);
        if (!systemConfigService.isExternalDomainEnabled()) {
            throw new BusinessException(403, "外部域名功能未开启");
        }
        String normalized = ExternalDomainNameUtil.normalizeDomain(request.getDomain());
        if (normalized.isEmpty() || !normalized.contains(".")) {
            throw new BusinessException(400, "请输入有效的域名");
        }
        assertNotInternalDomain(normalized);
        assertParentNsIfRequired(normalized);

        ExternalDomain existing = externalDomainMapper.selectOne(new LambdaQueryWrapper<ExternalDomain>()
                .eq(ExternalDomain::getDomain, normalized));
        if (existing != null) {
            if (existing.getUserId().equals(userId)) {
                throw new BusinessException(400, "您已添加该域名");
            }
            throw new BusinessException(400, "域名已存在于其他账号");
        }

        ExternalDomain domain = new ExternalDomain();
        domain.setUserId(userId);
        domain.setDomain(normalized);
        domain.setStatus(DomainStatusConstants.NORMAL);
        domain.setNsStatus(ExternalDomainNsStatusConstants.ABNORMAL);
        domain.setNsEverValid(0);
        domain.setRemind12hSent(0);
        try {
            externalDomainMapper.insert(domain);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(400, "该域名已存在");
        }

        externalDomainSyncService.ensureZoneSoaAndNs(domain);
        externalDomainNsService.refreshNsStatus(domain);
        dnsApiCacheService.evictDnsDataCaches();
    }

    @Transactional(rollbackFor = Exception.class)
    public void recoverDomain(Long userId, ExternalDomainAddRequest request) {
        if (!systemConfigService.isExternalDomainEnabled()) {
            throw new BusinessException(403, "外部域名功能未开启");
        }
        String normalized = ExternalDomainNameUtil.normalizeDomain(request.getDomain());
        ExternalDomain existing = externalDomainMapper.selectOne(new LambdaQueryWrapper<ExternalDomain>()
                .eq(ExternalDomain::getDomain, normalized));
        if (existing == null) {
            throw new BusinessException(404, "域名不存在，请直接添加");
        }
        if (existing.getUserId().equals(userId)) {
            throw new BusinessException(400, "该域名已在您的账号下");
        }

        securityThrottleService.ensureCooldownAllowed(
                recoveryTxtCooldownKey(normalized),
                RECOVERY_TXT_COOLDOWN_SECONDS,
                "TXT 验证检测过于频繁，请 "
        );

        String verifyFqdn = ExternalDomainNameUtil.buildVerifyHostFqdn(normalized);
        String expected = ExternalDomainVerifyUtil.computeVerifyValue(normalized, requireUsername(userId));
        List<String> txtValues = externalDomainDnsLookupService.lookupTxtRecords(verifyFqdn);
        if (!DnsLookupUtil.txtContainsValue(txtValues, expected)) {
            throw new BusinessException(400, "TXT 验证未通过，请检查验证记录稍后重试");
        }

        Long oldUserId = existing.getUserId();
        existing.setUserId(userId);
        externalDomainMapper.updateById(existing);
        externalDomainCacheService.evictUserDomainCaches(oldUserId, existing.getId());
        externalDomainCacheService.evictUserDomainCaches(userId, existing.getId());
        dnsApiCacheService.evictDnsDataCaches();

        notificationService.notifyUserByTemplate(
                userId,
                "external_domain_recover_success",
                Map.of("domain", normalized),
                "external_domain_recover_success"
        );
        notificationService.notifyUserByTemplate(
                oldUserId,
                "external_domain_recover_notice",
                Map.of("domain", normalized),
                "external_domain_recover_notice"
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public void verifyRecovery(Long userId, ExternalDomainAddRequest request) {
        recoverDomain(userId, request);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteDomain(Long userId, Long id, String confirmDomain) {
        ExternalDomain domain = externalDomainMapper.selectById(id);
        if (domain == null) {
            throw new BusinessException(404, "域名不存在");
        }
        if (!domain.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作该域名");
        }
        if (confirmDomain == null || !ExternalDomainNameUtil.normalizeDomain(confirmDomain).equals(domain.getDomain())) {
            throw new BusinessException(400, "请输入完整域名以确认删除");
        }
        deleteDomainInternal(domain);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteDomainByAdmin(Long id) {
        ExternalDomain domain = externalDomainMapper.selectById(id);
        if (domain == null) {
            throw new BusinessException(404, "域名不存在");
        }
        deleteDomainInternal(domain);
    }

    private void deleteDomainInternal(ExternalDomain domain) {
        externalDomainSyncService.deleteUpstreamZone(domain);
        externalDnsRecordMapper.delete(new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, domain.getId()));
        externalDomainDnssecCacheService.evict(domain.getId());
        externalDomainMapper.deleteById(domain.getId());
        dnsApiCacheService.evictDnsDataCaches();
    }

    public void refreshNsStatus(Long userId, Long id) {
        ExternalDomain domain = getOwnedDomain(id, userId);
        externalDomainNsService.refreshNsStatusManually(domain);
    }

    public ExternalDomainDetailVO getDetail(Long userId, Long id) {
        return externalDomainCacheService.getUserDomainDetail(userId, id, () -> loadDetail(userId, id));
    }

    private ExternalDomainDetailVO loadDetail(Long userId, Long id) {
        ExternalDomain domain = getOwnedDomain(id, userId);
        ExternalDomainDetailVO vo = new ExternalDomainDetailVO();
        BeanUtil.copyProperties(domain, vo);
        vo.setDomain(domain.getDomain());
        vo.setCreateTime(domain.getCreatedAt());
        vo.setExpectedNs(systemConfigService.getExternalDomainNsServers());
        vo.setNsStatusText(domain.getNsStatus() != null && domain.getNsStatus() == ExternalDomainNsStatusConstants.NORMAL
                ? "正常" : "NS异常");
        vo.setNsRefreshCooldownSeconds(externalDomainNsService.getManualRefreshCooldownSeconds(domain.getId()));
        vo.setDnssecEnabled(domain.getDnssecEnabled() != null ? domain.getDnssecEnabled() : 0);
        return vo;
    }

    public IPage<DomainVO> getUserExternalDomains(Long userId, Integer page, Integer size, String keyword, Integer status) {
        return externalDomainCacheService.getUserDomainList(userId, page, size, keyword, status,
                () -> loadUserExternalDomains(userId, page, size, keyword, status));
    }

    private IPage<DomainVO> loadUserExternalDomains(Long userId, Integer page, Integer size, String keyword, Integer status) {
        Page<ExternalDomain> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<ExternalDomain> query = new LambdaQueryWrapper<>();
        query.eq(ExternalDomain::getUserId, userId);
        if (status != null) {
            query.eq(ExternalDomain::getStatus, status);
        }
        if (keyword != null && !keyword.isEmpty()) {
            query.like(ExternalDomain::getDomain, keyword);
        }
        query.orderByDesc(ExternalDomain::getId);
        IPage<ExternalDomain> result = externalDomainMapper.selectPage(pageParam, query);
        List<Long> ids = result.getRecords().stream().map(ExternalDomain::getId).toList();
        Map<Long, Long> countMap = countRecords(ids);
        return result.convert(item -> toDomainVO(item, countMap.getOrDefault(item.getId(), 0L)));
    }

    public void updateUserRemark(Long id, UpdateRemarkRequest request, Long userId) {
        ExternalDomain domain = getOwnedDomain(id, userId);
        domain.setUserRemark(request.getUserRemark());
        externalDomainMapper.updateById(domain);
        externalDomainCacheService.evictUserDomainCaches(userId, id);
    }

    public ExternalDomain getOwnedDomain(Long id, Long userId) {
        ExternalDomain domain = externalDomainMapper.selectById(id);
        if (domain == null) {
            throw new BusinessException(404, "域名不存在");
        }
        if (!domain.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该域名");
        }
        return domain;
    }

    public DomainVO getOwnedDomainVo(Long id, Long userId) {
        ExternalDomain domain = getOwnedDomain(id, userId);
        long recordCount = externalDnsRecordMapper.selectCount(new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, id)
                .eq(ExternalDnsRecord::getDeleted, 0));
        return toDomainVO(domain, recordCount);
    }

    public ExternalDomain getById(Long id) {
        ExternalDomain domain = externalDomainMapper.selectById(id);
        if (domain == null) {
            throw new BusinessException(404, "域名不存在");
        }
        return domain;
    }

    private int getRecoveryTxtCooldownSeconds(String normalizedDomain) {
        return securityThrottleService.getCooldownRemainingSeconds(recoveryTxtCooldownKey(normalizedDomain));
    }

    private String recoveryTxtCooldownKey(String normalizedDomain) {
        return RECOVERY_TXT_COOLDOWN_KEY_PREFIX + normalizedDomain;
    }

    private String requireUsername(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null || user.getUsername() == null || user.getUsername().isBlank()) {
            throw new BusinessException(400, "无法获取当前用户信息");
        }
        return user.getUsername();
    }

    private void assertNotInternalDomain(String normalized) {
        List<RootDomain> roots = rootDomainMapper.selectList(null);
        for (RootDomain root : roots) {
            String rootDomain = ExternalDomainNameUtil.normalizeDomain(root.getDomain());
            if (ExternalDomainNameUtil.isSubdomainOf(normalized, rootDomain)) {
                throw new BusinessException(400, "不能添加站内域名或其子域名");
            }
        }
        List<Subdomain> subs = subdomainMapper.selectList(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getFullDomain, normalized));
        if (!subs.isEmpty()) {
            throw new BusinessException(400, "不能添加站内域名或其子域名");
        }
    }

    private void assertParentNsIfRequired(String normalized) {
        if (!externalDomainNsService.requiresParentNsDelegation(normalized)) {
            return;
        }
        String parentName = ExternalDomainNameUtil.getParentDomain(normalized);
        List<String> expected = systemConfigService.getExternalDomainNsServers();
        ExternalDomain parent = externalDomainMapper.selectOne(new LambdaQueryWrapper<ExternalDomain>()
                .eq(ExternalDomain::getDomain, parentName));
        if (parent == null) {
            return;
        }
        if (!externalDomainNsService.isNsPointingExpected(parent)) {
            throw new BusinessException(400, "需先完成父级域名 NS 接入");
        }
        String host = ExternalDomainNameUtil.getRelativeHostInParentZone(normalized, parentName);
        List<ExternalDnsRecord> nsRecords = externalDnsRecordMapper.selectList(new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, parent.getId())
                .eq(ExternalDnsRecord::getHostRecord, host)
                .eq(ExternalDnsRecord::getRecordType, "NS")
                .eq(ExternalDnsRecord::getStatus, 1)
                .eq(ExternalDnsRecord::getDeleted, 0));
        boolean delegated = false;
        for (ExternalDnsRecord record : nsRecords) {
            if (DnsLookupUtil.nsMatchesExpected(List.of(record.getRecordValue()), expected)) {
                delegated = true;
                break;
            }
        }
        if (!delegated) {
            throw new BusinessException(400, "需先在父级域名添加 NS 记录指向预期 NS：" + String.join(", ", expected));
        }
    }

    private DomainVO toDomainVO(ExternalDomain item, long recordCount) {
        DomainVO vo = new DomainVO();
        vo.setId(item.getId());
        vo.setDomain(item.getDomain());
        vo.setRootDomain("外部");
        vo.setStatus(item.getStatus());
        vo.setUserRemark(item.getUserRemark());
        vo.setNotice(item.getNotice());
        vo.setCreateTime(item.getCreatedAt());
        vo.setExpireTime(null);
        vo.setExpired(false);
        vo.setRecordCount(recordCount);
        vo.setDomainType("external");
        vo.setNsStatus(item.getNsStatus());
        vo.setDnsProvider("powerdns");
        vo.setAllowOperation(1);
        vo.setProviderMinTtl(1);
        vo.setProviderMaxTtl(864000);
        vo.setProviderMaxLoadBalance(100);
        vo.setProviderMaxSubdomainLevel(100);
        vo.setProviderDefaultTtl(600);
        return vo;
    }

    private Map<Long, Long> countRecords(List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        QueryWrapper<ExternalDnsRecord> q = new QueryWrapper<>();
        q.select("external_domain_id", "COUNT(*) AS count")
                .in("external_domain_id", ids)
                .eq("deleted", 0)
                .groupBy("external_domain_id");
        return externalDnsRecordMapper.selectMaps(q).stream()
                .collect(Collectors.toMap(
                        row -> Long.parseLong(String.valueOf(row.get("external_domain_id"))),
                        row -> Long.parseLong(String.valueOf(row.get("count"))),
                        (a, b) -> a
                ));
    }
}
