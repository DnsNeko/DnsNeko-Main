package com.dnsneko.backend.service;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.entity.DnsProviderAccount;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.DnsProviderAccountMapper;
import com.dnsneko.backend.mapper.RootDomainMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.util.AfterCommitExecutor;
import com.dnsneko.backend.vo.DnsProviderCapabilitiesVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RootDomainService extends ServiceImpl<RootDomainMapper, RootDomain> {

    private final DnsProviderAccountMapper accountMapper;
    private final DnsSyncService dnsSyncService;
    private final AliyunDnsService aliyunDnsService;
    private final TencentCloudDnsService tencentCloudDnsService;
    private final PowerDnsService powerDnsService;
    private final SubdomainMapper subdomainMapper;
    private final NotificationService notificationService;
    private final AfterCommitExecutor afterCommitExecutor;
    private final WhoisCacheService whoisCacheService;

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.ROOT_DOMAIN_LIST_CACHE, allEntries = true)
    public void saveRootDomain(RootDomain rootDomain) {
        DnsProviderAccount account = accountMapper.selectById(rootDomain.getAccountId());
        if (account == null) {
            throw new BusinessException("DNS账号不存在");
        }
        fillProviderInfo(rootDomain, account);
        this.save(rootDomain);
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.ROOT_DOMAIN_LIST_CACHE, allEntries = true)
    public void updateRootDomain(RootDomain rootDomain) {
        RootDomain oldDomain = this.getById(rootDomain.getId());
        if (oldDomain == null) {
            throw new BusinessException("根域名不存在");
        }

        // 检查关联账号
        DnsProviderAccount account = accountMapper.selectById(rootDomain.getAccountId());
        if (account == null) {
            throw new BusinessException("DNS账号不存在");
        }

        fillProviderInfo(rootDomain, account);

        boolean statusChanged = !oldDomain.getStatus().equals(rootDomain.getStatus());
        boolean nsServersChanged = !java.util.Objects.equals(
                normalizeNsText(oldDomain.getNsServers()),
                normalizeNsText(rootDomain.getNsServers()));
        Long rootDomainId = rootDomain.getId();

        // 状态变更检测
        this.updateById(rootDomain);

        if (statusChanged && rootDomain.getStatus() == 1) {
            afterCommitExecutor.execute(() -> dnsSyncService.suspendRootDomainSubdomains(rootDomainId));
            notifyRootDomainStatusChanged(rootDomain, true);
        }

        if (statusChanged && rootDomain.getStatus() == 0) {
            afterCommitExecutor.execute(() -> dnsSyncService.restoreRootDomainSubdomains(rootDomainId));
            notifyRootDomainStatusChanged(rootDomain, false);
        }

        if (nsServersChanged) {
            whoisCacheService.evictAll();
        }
    }

    private String normalizeNsText(String value) {
        if (value == null) {
            return "";
        }
        return value.trim();
    }

    private void notifyRootDomainStatusChanged(RootDomain rootDomain, boolean disabled) {
        List<Subdomain> subdomains = subdomainMapper.selectList(new LambdaQueryWrapper<Subdomain>()
                .select(Subdomain::getUserId, Subdomain::getFullDomain)
                .eq(Subdomain::getRootDomainId, rootDomain.getId())
                .orderByAsc(Subdomain::getId));
        if (subdomains == null || subdomains.isEmpty()) {
            return;
        }

        Map<Long, List<String>> domainsByUserId = subdomains.stream()
                .filter(item -> item.getUserId() != null && item.getFullDomain() != null && !item.getFullDomain().isBlank())
                .collect(Collectors.groupingBy(
                        Subdomain::getUserId,
                        LinkedHashMap::new,
                        Collectors.mapping(Subdomain::getFullDomain, Collectors.toList())
                ));
        if (domainsByUserId.isEmpty()) {
            return;
        }

        String rootDomainName = rootDomain.getDomain();
        String notice = rootDomain.getNotice();
        String title = disabled ? "根域名停用提醒" : "根域名恢复提醒";
        String type = "域名状态通知";
        String mailPushKey = disabled ? "domain_status_abnormal" : "domain_status_restore";
        Map<Long, NotificationService.PersonalizedNotificationContent> contentByUserId = new LinkedHashMap<>();

        for (Map.Entry<Long, List<String>> entry : domainsByUserId.entrySet()) {
            Long userId = entry.getKey();
            List<String> domains = entry.getValue();
            if (userId == null || domains == null || domains.isEmpty()) {
                continue;
            }
            String joinedDomains = String.join("，", domains);
            StringBuilder contentBuilder = new StringBuilder();
            if (disabled) {
                contentBuilder.append("根域名")
                        .append(rootDomainName)
                        .append("已停用，所有子域名已暂停使用，以下域名将暂停DNS解析且禁止操作：")
                        .append(joinedDomains)
                        .append("。");
            } else {
                contentBuilder.append("根域名")
                        .append(rootDomainName)
                        .append("已重新启用，所有子域名将恢复使用，以下域名将恢复可用状态，DNS解析陆续恢复：")
                        .append(joinedDomains)
                        .append("。");
            }
            if (notice != null && !notice.isBlank()) {
                contentBuilder.append("公告：").append(notice);
            }
            contentByUserId.put(userId, new NotificationService.PersonalizedNotificationContent(type, title, contentBuilder.toString()));
        }

        notificationService.notifyUsersWithPersonalizedContent(contentByUserId, mailPushKey);
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.ROOT_DOMAIN_LIST_CACHE, allEntries = true)
    public void refreshProviderInfoByAccountId(Long accountId) {
        if (accountId == null) {
            return;
        }
        DnsProviderAccount account = accountMapper.selectById(accountId);
        if (account == null) {
            throw new BusinessException("DNS账号不存在");
        }
        java.util.List<RootDomain> rootDomains = this.list(new LambdaQueryWrapper<RootDomain>()
                .eq(RootDomain::getAccountId, accountId));
        for (RootDomain rootDomain : rootDomains) {
            fillProviderInfo(rootDomain, account);
            this.updateById(rootDomain);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.ROOT_DOMAIN_LIST_CACHE, allEntries = true)
    public void refreshProviderInfo(Long rootDomainId) {
        if (rootDomainId == null) {
            return;
        }
        RootDomain rootDomain = this.getById(rootDomainId);
        if (rootDomain == null) {
            throw new BusinessException("根域名不存在");
        }
        DnsProviderAccount account = accountMapper.selectById(rootDomain.getAccountId());
        if (account == null) {
            throw new BusinessException("DNS账号不存在");
        }
        fillProviderInfo(rootDomain, account);
        this.updateById(rootDomain);
    }

    private void fillProviderInfo(RootDomain rootDomain, DnsProviderAccount account) {
        rootDomain.setDnsProvider(account.getProvider());
        try {
            DnsProviderCapabilitiesVO capabilities;
            if ("tencentcloud".equalsIgnoreCase(account.getProvider())) {
                capabilities = tencentCloudDnsService.describeCapabilities(
                        account.getAccessKey(),
                        account.getSecretKey(),
                        rootDomain.getDomain()
                );
                if (capabilities == null) {
                    throw new BusinessException("腾讯云账号下不存在该根域名");
                }
            } else if ("powerdns".equalsIgnoreCase(account.getProvider())) {
                capabilities = powerDnsService.describeCapabilities(
                        account.getAccessKey(),
                        account.getSecretKey(),
                        rootDomain.getDomain()
                );
                if (capabilities == null) {
                    throw new BusinessException("PowerDNS账号下不存在该根域名");
                }
            } else if ("aliyun".equalsIgnoreCase(account.getProvider())) {
                capabilities = aliyunDnsService.describeCapabilities(
                        account.getAccessKey(),
                        account.getSecretKey(),
                        rootDomain.getDomain()
                );
                if (capabilities == null) {
                    throw new BusinessException("阿里云账号下不存在该根域名");
                }
            } else {
                rootDomain.setProviderPlanCode(null);
                rootDomain.setProviderPlanName(null);
                rootDomain.setProviderMinTtl(null);
                rootDomain.setProviderMaxTtl(null);
                rootDomain.setProviderMaxLoadBalance(null);
                rootDomain.setProviderMaxSubdomainLevel(null);
                rootDomain.setProviderDefaultTtl(null);
                rootDomain.setProviderCapabilitySnapshot(null);
                return;
            }
            rootDomain.setProviderPlanCode(capabilities.getDomainPlanCode());
            rootDomain.setProviderPlanName(capabilities.getDomainPlanName());
            rootDomain.setProviderMinTtl(capabilities.getMinTtl());
            rootDomain.setProviderMaxTtl(capabilities.getMaxTtl());
            rootDomain.setProviderMaxLoadBalance(capabilities.getMaxLoadBalance());
            rootDomain.setProviderMaxSubdomainLevel(capabilities.getMaxSubdomainLevel());
            rootDomain.setProviderDefaultTtl(capabilities.getDefaultTtl());
            rootDomain.setProviderCapabilitySnapshot(JSONUtil.toJsonStr(capabilities));
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            String providerName = "tencentcloud".equalsIgnoreCase(account.getProvider()) ? "腾讯云" : ("powerdns".equalsIgnoreCase(account.getProvider()) ? "PowerDNS" : "阿里云");
            throw new BusinessException("查询" + providerName + "域名套餐能力失败: " + ex.getMessage());
        }
    }
}
