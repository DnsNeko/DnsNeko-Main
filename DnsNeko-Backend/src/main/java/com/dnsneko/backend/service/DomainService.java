package com.dnsneko.backend.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.constant.DomainStatusConstants;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.dto.DomainApplyRequest;
import com.dnsneko.backend.dto.UpdateRemarkRequest;
import com.dnsneko.backend.entity.DnsRecord;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.DnsRecordMapper;
import com.dnsneko.backend.mapper.RootDomainMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.vo.DomainVO;
import com.dnsneko.backend.vo.RootDomainVO;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.IDN;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 域名服务类
 */
@Service
@RequiredArgsConstructor
public class DomainService {

    private static final DateTimeFormatter APPLY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SubdomainMapper subdomainMapper;
    private final RootDomainMapper rootDomainMapper;
    private final UserMapper userMapper;
    private final DnsRecordMapper dnsRecordMapper;
    private final SystemConfigService systemConfigService;
    private final DomainLifecycleService domainLifecycleService;
    private final NotificationService notificationService;
    private final DnsSyncService dnsSyncService;
    private final UserRestrictionService userRestrictionService;
    private final AdminMailNotificationService adminMailNotificationService;
    private final DomainAvailabilityCacheService domainAvailabilityCacheService;
    private final ExternalDomainService externalDomainService;
    private final GithubBindingService githubBindingService;

    /**
     * 获取可用根域名列表
     */
    @Cacheable(cacheNames = RedisCacheConfig.ROOT_DOMAIN_LIST_CACHE, key = "'available:' + (#registerTier == null ? 'all' : #registerTier)", unless = "#result == null")
    public List<RootDomainVO> getRootDomains(Integer registerTier) {
        LambdaQueryWrapper<RootDomain> query = new LambdaQueryWrapper<>();
        query.eq(RootDomain::getStatus, 0)
             .eq(RootDomain::getIsHidden, 0);
        if (registerTier != null) {
            query.eq(RootDomain::getRegisterTier, registerTier);
        }
        query.orderByAsc(RootDomain::getDisplayOrder);
        
        List<RootDomain> list = rootDomainMapper.selectList(query);
        return list.stream().map(item -> {
            RootDomainVO vo = new RootDomainVO();
            vo.setId(item.getId());
            vo.setDomain(item.getDomain());
            vo.setIntroduction(item.getIntroduction());
            vo.setRemark(item.getRemark());
            vo.setStatus(item.getStatus());
            vo.setAllowRegister(item.getAllowRegister());
            vo.setDnsProvider(item.getDnsProvider());
            vo.setProviderPlanCode(item.getProviderPlanCode());
            vo.setProviderPlanName(item.getProviderPlanName());
            vo.setProviderMinTtl(item.getProviderMinTtl());
            vo.setProviderMaxTtl(item.getProviderMaxTtl());
            vo.setProviderMaxLoadBalance(item.getProviderMaxLoadBalance());
            vo.setProviderMaxSubdomainLevel(item.getProviderMaxSubdomainLevel());
            vo.setProviderDefaultTtl(item.getProviderDefaultTtl());
            vo.setProviderCapabilitySnapshot(item.getProviderCapabilitySnapshot());
            vo.setRegisterDuration(item.getRegisterDuration());
            vo.setRenewDays(item.getRenewDays());
            vo.setRegisterTier(item.getRegisterTier() != null ? item.getRegisterTier() : 0);
            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 检查域名是否可用
     */
    public void checkDomainAvailability(DomainApplyRequest request, Long userId) {
        userRestrictionService.assertCanApplyDomain(userId);
        // 检查用户状态
        User user = userMapper.selectById(userId);
        if (user == null || user.getStatus() != 0) {
            throw BusinessException.keyed(403, "domain.apply.account_status_invalid");
        }

        int maxDomains = user.getDomainLimit() != null ? user.getDomainLimit() : systemConfigService.getIntConfigValue("max_domains_per_user", 50);
        long userDomainCount = subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getUserId, userId)
                .in(Subdomain::getStatus, 0, 1, 2)); // 审核中、正常、禁止操作
        if (userDomainCount >= maxDomains) {
            throw BusinessException.keyed(400, "domain.apply.limit_reached", maxDomains);
        }

        // 检查每日申请次数
        String maxDailyStr = systemConfigService.getConfigValue("max_daily_applications");
        int maxDaily = maxDailyStr != null ? Integer.parseInt(maxDailyStr) : 10;
        LocalDateTime todayStart = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        long todayApplications = subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getUserId, userId)
                .ge(Subdomain::getRegisterTime, todayStart));
        if (todayApplications >= maxDaily) {
            throw BusinessException.keyed(400, "domain.apply.daily_limit_reached", maxDaily);
        }

        // 检查用途说明是否必填
        String requireReasonStr = systemConfigService.getConfigValue("require_application_reason");
        boolean requireReason = requireReasonStr == null || "true".equals(requireReasonStr);
        if (requireReason && (request.getRemark() == null || request.getRemark().trim().isEmpty())) {
            throw BusinessException.keyed(400, "domain.apply.purpose_required");
        }

        // 验证域名前缀格式
        String prefix = request.getPrefix();
        if (prefix == null || prefix.trim().isEmpty()) {
            throw BusinessException.keyed(400, "domain.availability.prefix_empty");
        }
        if (prefix.contains(".")) {
            throw BusinessException.keyed(400, "domain.apply.subdomain_level_only");
        }
        
        // 获取前缀长度范围配置
        String lengthRangeStr = systemConfigService.getConfigValue("prefix_length_range");
        int minLength = 2;
        int maxLength = 63;
        if (lengthRangeStr != null && lengthRangeStr.matches("^\\d+-\\d+$")) {
            String[] parts = lengthRangeStr.split("-");
            minLength = Integer.parseInt(parts[0]);
            maxLength = Integer.parseInt(parts[1]);
            // 确保范围在1-63之间
            minLength = Math.max(1, Math.min(minLength, 63));
            maxLength = Math.max(1, Math.min(maxLength, 63));
            if (minLength > maxLength) {
                minLength = 2;
                maxLength = 63;
            }
        }
        
        // 前缀长度验证
        if (prefix.length() < minLength) {
            throw BusinessException.keyed(400, "domain.availability.prefix_too_short", minLength);
        }
        if (prefix.length() > maxLength) {
            throw BusinessException.keyed(400, "domain.availability.prefix_too_long", maxLength);
        }
        
        // 检查是否允许特殊字符
        String allowSpecialCharsStr = systemConfigService.getConfigValue("allow_special_chars");
        boolean allowSpecialChars = "true".equals(allowSpecialCharsStr);
        String normalizedPrefix = prefix.trim().toLowerCase();
        String unicodePrefix;
        try {
            unicodePrefix = IDN.toUnicode(normalizedPrefix);
        } catch (Exception e) {
            unicodePrefix = normalizedPrefix;
        }
        
        if (!allowSpecialChars) {
            // 标准验证：只能包含小写字母、数字和连字符，且不能以连字符开头或结尾
            if (!normalizedPrefix.matches("^[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?$")) {
                throw BusinessException.keyed(400, "domain.availability.prefix_charset");
            }
            // 禁止 punycode 形式的 IDN（xn-- 前缀）
            if (normalizedPrefix.startsWith("xn--")) {
                throw BusinessException.keyed(400, "domain.availability.idn_disabled");
            }
        }
        
        // 验证用途说明长度
        if (request.getRemark() != null && request.getRemark().length() > 200) {
            throw BusinessException.keyed(400, "domain.apply.purpose_too_long");
        }

        // 检查根域名
        RootDomain rootDomain = rootDomainMapper.selectById(request.getRootDomainId());
        if (rootDomain == null || rootDomain.getStatus() != 0 || rootDomain.getAllowRegister() != 1) {
            throw BusinessException.keyed(400, "domain.apply.suffix_unavailable");
        }

        int registerTier = rootDomain.getRegisterTier() != null ? rootDomain.getRegisterTier() : 0;
        if (registerTier == 1) {
            githubBindingService.assertValidBindingForAdvancedDomain(userId);
        }
        // 检查域名保留词
        String blackKeywordsStr = systemConfigService.getConfigValue("black_keywords");
        if (blackKeywordsStr != null && !blackKeywordsStr.trim().isEmpty()) {
            String[] blackKeywords = blackKeywordsStr.split(",");
            for (String keyword : blackKeywords) {
                String kw = keyword.trim().toLowerCase();
                if (kw.equals(normalizedPrefix) || kw.equals(unicodePrefix.toLowerCase())) {
                    throw BusinessException.keyed(400, "domain.availability.temporarily_unavailable");
                }
            }
        }

        // 构造完整域名
        String fullDomain = request.getPrefix() + "." + rootDomain.getDomain();

        // 检查域名是否已存在
        LambdaQueryWrapper<Subdomain> query = new LambdaQueryWrapper<>();
        query.eq(Subdomain::getFullDomain, fullDomain);
        Subdomain existing = subdomainMapper.selectOne(query);
        
        if (existing != null) {
            if (existing.getStatus() == 0) {
                 throw BusinessException.keyed(400, "domain.availability.temporarily_unavailable_retry");
            } else {
                 throw BusinessException.keyed(400, "domain.availability.registered");
            }
        }
    }

    /**
     * 申请域名
     */
    @Transactional(rollbackFor = Exception.class)
    public void applyDomain(DomainApplyRequest request, Long userId) {
        checkDomainAvailability(request, userId);

        User user = userMapper.selectById(userId);
        RootDomain rootDomain = rootDomainMapper.selectById(request.getRootDomainId());
        String fullDomain = request.getPrefix() + "." + rootDomain.getDomain();

        String normalizedPrefix = request.getPrefix().trim().toLowerCase();
        String unicodePrefix;
        try {
            unicodePrefix = IDN.toUnicode(normalizedPrefix);
        } catch (Exception e) {
            unicodePrefix = normalizedPrefix;
        }

        // 检查自动审核设置
        String autoReviewStr = systemConfigService.getConfigValue("auto_review");
        boolean autoReview = "true".equals(autoReviewStr);
        int initialStatus = 0; // 默认审核中
        
        if (autoReview) {
             // 检查是否包含屏蔽词
             String blockedWordsStr = systemConfigService.getConfigValue("auto_review_blocked_words");
             boolean containsBlockedWord = false;
            
            if (blockedWordsStr != null && !blockedWordsStr.trim().isEmpty()) {
                String[] blockedWords = blockedWordsStr.split(",");
                for (String word : blockedWords) {
                    String w = word.trim().toLowerCase();
                    if (!w.isEmpty()) {
                        String unicodeLower = unicodePrefix.toLowerCase();
                        if (normalizedPrefix.contains(w) || unicodeLower.contains(w)) {
                            containsBlockedWord = true;
                            break;
                        }
                    }
                }
            }
            
            // 如果不包含屏蔽词，自动通过
            if (!containsBlockedWord) {
                initialStatus = 1; // 已注册
             }
         }

        boolean autoApproved = autoReview && initialStatus == 1;

         LocalDateTime applyTime = LocalDateTime.now();

         // 创建子域名记录
         Subdomain subdomain = new Subdomain();
        subdomain.setUserId(userId);
        subdomain.setRootDomainId(rootDomain.getId());
        subdomain.setSubdomain(request.getPrefix());
        subdomain.setFullDomain(fullDomain);
        subdomain.setStatus(initialStatus);
        subdomain.setApplyReason(request.getRemark());
        subdomain.setRegisterTime(applyTime);
        
        // Calculate expire time
        int duration = rootDomain.getRegisterDuration() != null ? rootDomain.getRegisterDuration() : 1;
        subdomain.setExpireTime(applyTime.plusYears(duration));

        try {
            subdomainMapper.insert(subdomain);
        } catch (DuplicateKeyException e) {
            throw BusinessException.keyed(400, "domain.availability.registered");
        }
        domainAvailabilityCacheService.clearAll();

         adminMailNotificationService.notifyByTemplate(
                 "admin_domain_apply_notice_mail",
                 Map.of(
                         "username", user.getUsername(),
                         "email", user.getEmail(),
                         "domain", fullDomain,
                         "rootDomain", rootDomain.getDomain(),
                         "remark", request.getRemark() == null || request.getRemark().trim().isEmpty() ? "无" : request.getRemark().trim(),
                        "applyTime", applyTime.format(APPLY_TIME_FORMATTER),
                        "autoReviewResult", autoApproved ? "自动审核已通过此条申请" : ""
                 ),
                 "admin_domain_apply_notice"
         );

        if (autoApproved) {
            notificationService.notifyUserByTemplate(
                    userId,
                    "domain_audit_passed",
                    Map.of(
                            "domain", fullDomain,
                            "reason", "自动审核通过"
                    ),
                    "domain_audit_result"
            );
        } else {
            notificationService.notifyUserByTemplate(
                    userId,
                    "domain_apply",
                    Map.of("domain", fullDomain),
                    "domain_apply"
            );
        }
    }

    /**
     * 续期域名
     */
    @Transactional(rollbackFor = Exception.class)
    public void renewDomain(Long id, Long userId, Integer years) {
        renewDomainInternal(id, userId, years, false, false);
    }

    @Transactional(rollbackFor = Exception.class)
    public void renewDomainByAdmin(Long id, Integer years) {
        renewDomainInternal(id, null, years, true, true);
    }

    @Transactional(rollbackFor = Exception.class)
    public void renewDomainByShop(Long id, Long userId, Integer years) {
        renewDomainInternal(id, userId, years, false, true);
    }

    private void renewDomainInternal(Long id, Long userId, Integer years, boolean ignoreStatusRestriction, boolean ignoreRenewWindowRestriction) {
        Subdomain subdomain = subdomainMapper.selectById(id);
        if (subdomain == null) {
            throw BusinessException.keyed(404, "domain.not_found");
        }

        if (userId != null && !subdomain.getUserId().equals(userId)) {
            throw BusinessException.keyed(403, "domain.operation.forbidden");
        }

        RootDomain rootDomain = rootDomainMapper.selectById(subdomain.getRootDomainId());
        if (rootDomain == null) {
            throw BusinessException.keyed(500, "dns.root_domain.not_found");
        }

        if (!ignoreStatusRestriction) {
            if (subdomain.getStatus() == DomainStatusConstants.FROZEN || subdomain.getStatus() == DomainStatusConstants.BANNED) {
                throw BusinessException.keyed(400, "domain.renew.frozen_or_banned");
            }

            if (subdomain.getStatus() != DomainStatusConstants.NORMAL
                    && subdomain.getStatus() != DomainStatusConstants.FORBIDDEN) {
                throw BusinessException.keyed(400, "domain.renew.status_not_renewable");
            }
        }

        // Check renewal window
        LocalDateTime expireTime = subdomain.getExpireTime();
        if (expireTime == null) {
             // If no expire time, maybe it was permanent or old data. 
             // Treat as expiring now or set a default. 
             // For now, let's assume if null, it's permanent? But user wants renewal feature.
             // Let's set it to now if null.
             expireTime = LocalDateTime.now();
        }
        
        LocalDateTime now = LocalDateTime.now();
        int renewDays = rootDomain.getRenewDays() != null ? rootDomain.getRenewDays() : 30;
        
        // Only allow renew if within window (expireTime - now <= renewDays)
        // Or if already expired? The requirement says "到期前几天可续期". Usually implies before expiration.
        // But if expired, user might want to renew too (within a grace period?).
        // Requirement: "在到期前剩余天数小于等于配置天数时可点击续期"
        // So: remaining days <= renewDays.
        // remaining days = ChronoUnit.DAYS.between(now, expireTime)
        
        long remainingDays = java.time.temporal.ChronoUnit.DAYS.between(now, expireTime);
        
        if (!ignoreRenewWindowRestriction && remainingDays > renewDays) {
             throw BusinessException.keyed(400, "domain.renew.too_early");
        }

        int renewYears = years == null ? (rootDomain.getRegisterDuration() != null ? rootDomain.getRegisterDuration() : 1) : years;
        if (renewYears < 1 || renewYears > 10) {
            throw BusinessException.keyed(400, "domain.renew.years_range");
        }

        // Calculate new expire time
        LocalDateTime newExpireTime = expireTime.isBefore(now) ? now.plusYears(renewYears) : expireTime.plusYears(renewYears);
        
        subdomain.setExpireTime(newExpireTime);
        subdomainMapper.updateById(subdomain);
        dnsSyncService.restoreSubdomainResolution(subdomain.getId());
        notificationService.notifyUserByTemplate(
                subdomain.getUserId(),
                "domain_renew_success",
                Map.of(
                        "domain", subdomain.getFullDomain(),
                        "years", renewYears,
                        "expireTime", newExpireTime
                ),
                "domain_renew_success"
        );
    }

    /**
     * 获取用户域名列表
     */
    public IPage<DomainVO> getUserDomains(Long userId, Integer page, Integer size, String keyword, Integer status) {
        return getUserDomains(userId, page, size, keyword, status, "internal");
    }

    public IPage<DomainVO> getUserDomains(Long userId, Integer page, Integer size, String keyword, Integer status, String scope) {
        if ("external".equalsIgnoreCase(scope)) {
            return externalDomainService.getUserExternalDomains(userId, page, size, keyword, status);
        }
        if ("all".equalsIgnoreCase(scope)) {
            return getMergedUserDomains(userId, page, size, keyword, status);
        }
        return getInternalUserDomains(userId, page, size, keyword, status);
    }

    private IPage<DomainVO> getInternalUserDomains(Long userId, Integer page, Integer size, String keyword, Integer status) {
        Page<Subdomain> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Subdomain> query = new LambdaQueryWrapper<>();
        query.eq(Subdomain::getUserId, userId);

        if (status != null) {
            if (status == DomainStatusConstants.EXPIRED) {
                query.isNotNull(Subdomain::getExpireTime)
                        .le(Subdomain::getExpireTime, LocalDateTime.now());
            } else {
                query.eq(Subdomain::getStatus, status);
            }
        }

        if (keyword != null && !keyword.isEmpty()) {
            query.like(Subdomain::getFullDomain, keyword);
        }

        query.orderByDesc(Subdomain::getId);

        IPage<Subdomain> result = subdomainMapper.selectPage(pageParam, query);
        List<Subdomain> records = result.getRecords();

        List<Long> rootDomainIds = records.stream()
                .map(Subdomain::getRootDomainId)
                .distinct()
                .toList();
        Map<Long, RootDomain> rootDomainMap = rootDomainIds.isEmpty()
                ? Map.of()
                : rootDomainMapper.selectBatchIds(rootDomainIds).stream()
                .collect(Collectors.toMap(RootDomain::getId, item -> item, (left, right) -> left));

        List<Long> subdomainIds = records.stream()
                .map(Subdomain::getId)
                .toList();
        Map<Long, Long> recordCountMap;
        if (subdomainIds.isEmpty()) {
            recordCountMap = Map.of();
        } else {
            QueryWrapper<DnsRecord> recordCountQuery = new QueryWrapper<>();
            recordCountQuery.select("subdomain_id", "COUNT(*) AS count")
                    .in("subdomain_id", subdomainIds)
                    .groupBy("subdomain_id");
            recordCountMap = dnsRecordMapper.selectMaps(recordCountQuery).stream()
                    .collect(Collectors.toMap(
                            row -> Long.parseLong(String.valueOf(row.get("subdomain_id"))),
                            row -> Long.parseLong(String.valueOf(row.get("count"))),
                            (left, right) -> left
                    ));
        }

        return result.convert(item -> {
            DomainVO vo = new DomainVO();
            BeanUtil.copyProperties(item, vo);
            vo.setDomain(item.getFullDomain());
            vo.setApplyReason(item.getApplyReason());
            vo.setUserRemark(item.getUserRemark());
            vo.setNotice(item.getNotice()); // Map notice
            vo.setCreateTime(item.getCreatedAt());
            boolean expired = domainLifecycleService.isExpired(item);
            vo.setExpired(expired);
            vo.setExpiredNotice(expired ? domainLifecycleService.buildExpiredOperationNotice(item) : null);

            // 获取根域名信息
            RootDomain root = rootDomainMap.get(item.getRootDomainId());
            if (root != null) {
                vo.setRootDomain("." + root.getDomain());
                vo.setRootStatus(root.getStatus());
                vo.setRootNotice(root.getNotice());
                vo.setAllowOperation(root.getAllowOperation());
                vo.setDnsProvider(root.getDnsProvider());
                vo.setProviderPlanCode(root.getProviderPlanCode());
                vo.setProviderPlanName(root.getProviderPlanName());
                vo.setProviderMinTtl(root.getProviderMinTtl());
                vo.setProviderMaxTtl(root.getProviderMaxTtl());
                vo.setProviderMaxLoadBalance(root.getProviderMaxLoadBalance());
                vo.setProviderMaxSubdomainLevel(root.getProviderMaxSubdomainLevel());
                vo.setProviderDefaultTtl(root.getProviderDefaultTtl());
                vo.setProviderCapabilitySnapshot(root.getProviderCapabilitySnapshot());
                vo.setRegisterDuration(root.getRegisterDuration());
                vo.setRenewDays(root.getRenewDays());
                vo.setRegisterTier(root.getRegisterTier() != null ? root.getRegisterTier() : 0);
            }

            // Count DNS records
            vo.setRecordCount(recordCountMap.getOrDefault(item.getId(), 0L));
            vo.setDomainType("internal");

            return vo;
        });
    }

    private IPage<DomainVO> getMergedUserDomains(Long userId, Integer page, Integer size, String keyword, Integer status) {
        IPage<DomainVO> internalAll = getInternalUserDomains(userId, 1, Integer.MAX_VALUE, keyword, status);
        IPage<DomainVO> externalAll = externalDomainService.getUserExternalDomains(userId, 1, Integer.MAX_VALUE, keyword, status);
        List<DomainVO> merged = new ArrayList<>(internalAll.getRecords());
        merged.addAll(externalAll.getRecords());
        merged.sort(Comparator.comparing(DomainVO::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder())));
        int from = Math.max(0, (page - 1) * size);
        int to = Math.min(merged.size(), from + size);
        List<DomainVO> slice = from >= merged.size() ? List.of() : merged.subList(from, to);
        Page<DomainVO> result = new Page<>(page, size, merged.size());
        result.setRecords(slice);
        return result;
    }
    
    /**
     * 获取域名详情
     */
    public DomainVO getDomainDetail(Long id, Long userId) {
        Subdomain subdomain = subdomainMapper.selectById(id);
        if (subdomain == null) {
            throw BusinessException.keyed(404, "domain.not_found");
        }
        
        if (!subdomain.getUserId().equals(userId)) {
            throw BusinessException.keyed(403, "domain.access.forbidden");
        }
        
        DomainVO vo = new DomainVO();
        BeanUtil.copyProperties(subdomain, vo);
        vo.setDomain(subdomain.getFullDomain());
        vo.setApplyReason(subdomain.getApplyReason());
        vo.setUserRemark(subdomain.getUserRemark());
        vo.setNotice(subdomain.getNotice()); // Map notice
        vo.setCreateTime(subdomain.getCreatedAt());
        boolean expired = domainLifecycleService.isExpired(subdomain);
        vo.setExpired(expired);
        vo.setExpiredNotice(expired ? domainLifecycleService.buildExpiredOperationNotice(subdomain) : null);
        vo.setDomainType("internal");
        
        RootDomain root = rootDomainMapper.selectById(subdomain.getRootDomainId());
        if (root != null) {
            vo.setRootDomain("." + root.getDomain());
            vo.setRootStatus(root.getStatus());
            vo.setRootNotice(root.getNotice());
            vo.setAllowOperation(root.getAllowOperation());
            vo.setDnsProvider(root.getDnsProvider());
            vo.setProviderPlanCode(root.getProviderPlanCode());
            vo.setProviderPlanName(root.getProviderPlanName());
            vo.setProviderMinTtl(root.getProviderMinTtl());
            vo.setProviderMaxTtl(root.getProviderMaxTtl());
            vo.setProviderMaxLoadBalance(root.getProviderMaxLoadBalance());
            vo.setProviderMaxSubdomainLevel(root.getProviderMaxSubdomainLevel());
            vo.setProviderDefaultTtl(root.getProviderDefaultTtl());
            vo.setProviderCapabilitySnapshot(root.getProviderCapabilitySnapshot());
            vo.setRegisterDuration(root.getRegisterDuration());
            vo.setRenewDays(root.getRenewDays());
            vo.setRegisterTier(root.getRegisterTier() != null ? root.getRegisterTier() : 0);
        }
        
        return vo;
    }

    /**
     * 更新域名备注
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateUserRemark(Long id, UpdateRemarkRequest request, Long userId) {
        Subdomain subdomain = subdomainMapper.selectById(id);
        if (subdomain == null) {
            throw BusinessException.keyed(404, "domain.not_found");
        }
        
        if (!subdomain.getUserId().equals(userId)) {
            throw BusinessException.keyed(403, "domain.operation.forbidden");
        }
        
        subdomain.setUserRemark(request.getUserRemark());
        subdomainMapper.updateById(subdomain);
    }
}
