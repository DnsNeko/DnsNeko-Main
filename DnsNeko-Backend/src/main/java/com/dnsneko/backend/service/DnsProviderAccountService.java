package com.dnsneko.backend.service;

import com.aliyun.alidns20150109.models.DescribeDomainsResponseBody;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dnsneko.backend.entity.DnsProviderAccount;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.DnsProviderAccountMapper;
import com.dnsneko.backend.mapper.RootDomainMapper;
import com.dnsneko.backend.vo.TencentCloudDomainSummaryVO;
import com.tencentcloudapi.dnspod.v20210323.models.DescribeDomainListResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DnsProviderAccountService extends ServiceImpl<DnsProviderAccountMapper, DnsProviderAccount> {

    @Autowired
    private AliyunDnsService aliyunDnsService;

    @Autowired
    private TencentCloudDnsService tencentCloudDnsService;

    @Autowired
    private RootDomainService rootDomainService;

    @Autowired
    private RootDomainMapper rootDomainMapper;

    @Autowired
    private PowerDnsService powerDnsService;

    /**
     * Add or Update Account.
     * Before saving, it tests the connection.
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveAccount(DnsProviderAccount account) {
        if (!"aliyun".equalsIgnoreCase(account.getProvider()) && !"tencentcloud".equalsIgnoreCase(account.getProvider()) && !"powerdns".equalsIgnoreCase(account.getProvider())) {
            throw new BusinessException("仅支持阿里云、腾讯云与PowerDNS账号");
        }

        try {
            if ("tencentcloud".equalsIgnoreCase(account.getProvider())) {
                DescribeDomainListResponse response = tencentCloudDnsService.listDomains(account.getAccessKey(), account.getSecretKey(), 1L, 1L);
                account.setDomainCount(response.getDomainCountInfo() == null || response.getDomainCountInfo().getAllTotal() == null
                        ? 0
                        : response.getDomainCountInfo().getAllTotal().intValue());
            } else if ("powerdns".equalsIgnoreCase(account.getProvider())) {
                Map<String, Object> result = (Map<String, Object>) powerDnsService.listDomains(account.getAccessKey(), account.getSecretKey(), 1L, 1L);
                List<?> domains = (List<?>) result.get("domains");
                account.setDomainCount(domains == null ? 0 : domains.size());
            } else {
                DescribeDomainsResponseBody response = aliyunDnsService.listDomains(account.getAccessKey(), account.getSecretKey(), 1L, 1L);
                account.setDomainCount(Math.toIntExact(response.getTotalCount()));
            }
            account.setStatus(0);
        } catch (Exception e) {
            account.setStatus(1);
            throw new BusinessException("Connection failed: " + e.getMessage());
        }

        this.saveOrUpdate(account);
    }

    public IPage<DnsProviderAccount> pageWithRootDomainCount(IPage<DnsProviderAccount> page) {
        IPage<DnsProviderAccount> result = this.page(page);
        fillRootDomainCount(result.getRecords());
        return result;
    }

    public List<DnsProviderAccount> listWithRootDomainCount() {
        List<DnsProviderAccount> list = this.list();
        fillRootDomainCount(list);
        return list;
    }

    /**
     * Sync account info (domain count, status)
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncAccountInfo(Long id) {
        DnsProviderAccount account = this.getById(id);
        if (account == null) return;
        
        try {
            if ("tencentcloud".equalsIgnoreCase(account.getProvider())) {
                DescribeDomainListResponse response = tencentCloudDnsService.listDomains(account.getAccessKey(), account.getSecretKey(), 1L, 1L);
                account.setDomainCount(response.getDomainCountInfo() == null || response.getDomainCountInfo().getAllTotal() == null
                        ? 0
                        : response.getDomainCountInfo().getAllTotal().intValue());
            } else if ("powerdns".equalsIgnoreCase(account.getProvider())) {
                @SuppressWarnings("unchecked")
                Map<String, Object> response = (Map<String, Object>) powerDnsService.listDomains(account.getAccessKey(), account.getSecretKey(), 1L, 1L);
                account.setDomainCount(response.containsKey("total") ? ((Number) response.get("total")).intValue() : 0);
            } else {
                DescribeDomainsResponseBody response = aliyunDnsService.listDomains(account.getAccessKey(), account.getSecretKey(), 1L, 1L);
                account.setDomainCount(Math.toIntExact(response.getTotalCount()));
            }
            account.setStatus(0);
        } catch (Exception e) {
            account.setStatus(1);
        }
        this.updateById(account);
        if (account.getStatus() == 0) {
            rootDomainService.refreshProviderInfoByAccountId(account.getId());
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteAccount(Long id) {
        Long rootDomainCount = rootDomainMapper.selectCount(new LambdaQueryWrapper<RootDomain>()
                .eq(RootDomain::getAccountId, id));
        if (rootDomainCount != null && rootDomainCount > 0) {
            throw new BusinessException(400, "该DNS账号下仍存在根域名，无法删除");
        }
        this.removeById(id);
    }

    /**
     * Get domain count for an account (Real-time from API or cached?)
     * For now, let's fetch real-time or just return 0 if not needed for list immediately.
     * The requirement says "List displays... domain count".
     * Fetching real-time for a list might be slow.
     * Maybe we just fetch it when refreshing or detail view.
     * Let's add a method to fetch domains from the provider for this account.
     */
    public Object listDomainsFromProvider(Long accountId, Long page, Long size) {
        DnsProviderAccount account = this.getById(accountId);
        if (account == null) {
            throw new BusinessException("Account not found");
        }
        try {
            if ("tencentcloud".equalsIgnoreCase(account.getProvider())) {
                DescribeDomainListResponse response = tencentCloudDnsService.listDomains(account.getAccessKey(), account.getSecretKey(), page, size);
                List<TencentCloudDomainSummaryVO> domains = tencentCloudDnsService.toDomainSummaries(response);
                Map<String, Object> result = new HashMap<>();
                result.put("total", response.getDomainCountInfo() == null ? domains.size() : response.getDomainCountInfo().getAllTotal());
                result.put("domains", domains);
                return result;
            } else if ("powerdns".equalsIgnoreCase(account.getProvider())) {
                return powerDnsService.listDomains(account.getAccessKey(), account.getSecretKey(), page, size);
            }
            return aliyunDnsService.listDomains(account.getAccessKey(), account.getSecretKey(), page, size);
        } catch (Exception e) {
            throw new BusinessException("Failed to fetch domains: " + e.getMessage());
        }
    }

    private void fillRootDomainCount(List<DnsProviderAccount> accounts) {
        if (accounts == null || accounts.isEmpty()) {
            return;
        }
        for (DnsProviderAccount account : accounts) {
            Long count = rootDomainMapper.selectCount(new LambdaQueryWrapper<RootDomain>()
                    .eq(RootDomain::getAccountId, account.getId()));
            account.setRootDomainCount(count == null ? 0L : count);
        }
    }
}
