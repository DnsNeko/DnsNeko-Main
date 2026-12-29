package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.entity.DnsProviderAccount;
import com.dnsneko.backend.entity.EAliasUpdateTask;
import com.dnsneko.backend.mapper.DnsProviderAccountMapper;
import com.dnsneko.backend.mapper.EAliasUpdateTaskMapper;
import com.dnsneko.backend.service.EAliasResolutionService.ResolvedAddresses;
import com.dnsneko.backend.util.EAliasUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EAliasUpdateTaskService {

    private final EAliasUpdateTaskMapper eAliasUpdateTaskMapper;
    private final EAliasResolutionService eAliasResolutionService;
    private final PowerDnsService powerDnsService;
    private final DnsProviderAccountMapper dnsProviderAccountMapper;

    @Transactional(rollbackFor = Exception.class)
    public void saveOrUpdateTask(String domainType,
                                 Long dnsRecordId,
                                 String zoneName,
                                 String hostRecord,
                                 String upstreamRr,
                                 String fullName,
                                 String targetDomain,
                                 ResolvedAddresses resolved,
                                 Long upstreamAccountId,
                                 String upstreamRecordId,
                                 Integer ttl,
                                 boolean enabled) {
        EAliasUpdateTask task = eAliasUpdateTaskMapper.selectOne(new LambdaQueryWrapper<EAliasUpdateTask>()
                .eq(EAliasUpdateTask::getDomainType, domainType)
                .eq(EAliasUpdateTask::getDnsRecordId, dnsRecordId));
        if (task == null) {
            task = new EAliasUpdateTask();
            task.setDomainType(domainType);
            task.setDnsRecordId(dnsRecordId);
        }
        task.setZoneName(zoneName);
        task.setHostRecord(hostRecord);
        task.setUpstreamRr(upstreamRr);
        task.setFullName(fullName);
        task.setTargetDomain(targetDomain);
        task.setResolvedIpv4(EAliasUtil.joinIps(resolved.ipv4()));
        task.setResolvedIpv6(EAliasUtil.joinIps(resolved.ipv6()));
        task.setUpstreamAccountId(upstreamAccountId);
        task.setUpstreamRecordId(upstreamRecordId);
        task.setTtl(ttl == null ? 600 : ttl);
        task.setStatus(enabled ? 1 : 0);
        task.setLastUpdateAt(LocalDateTime.now());
        task.setLastError(null);
        if (task.getId() == null) {
            eAliasUpdateTaskMapper.insert(task);
        } else {
            eAliasUpdateTaskMapper.updateById(task);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteByRecord(String domainType, Long dnsRecordId) {
        eAliasUpdateTaskMapper.delete(new LambdaQueryWrapper<EAliasUpdateTask>()
                .eq(EAliasUpdateTask::getDomainType, domainType)
                .eq(EAliasUpdateTask::getDnsRecordId, dnsRecordId));
    }

    public int refreshAllActiveTasks() {
        List<EAliasUpdateTask> tasks = eAliasUpdateTaskMapper.selectList(new LambdaQueryWrapper<EAliasUpdateTask>()
                .eq(EAliasUpdateTask::getStatus, 1));
        int updated = 0;
        int failed = 0;
        for (EAliasUpdateTask task : tasks) {
            try {
                if (refreshTask(task)) {
                    updated++;
                }
            } catch (Exception e) {
                failed++;
                log.warn("[E-ALIAS] refresh task {} failed: {}", task.getId(), e.getMessage());
                task.setLastError(trimError(e.getMessage()));
                eAliasUpdateTaskMapper.updateById(task);
            }
        }
        log.info("[E-ALIAS] refresh finished: total={}, updated={}, failed={}", tasks.size(), updated, failed);
        return updated;
    }

    public boolean refreshTask(EAliasUpdateTask task) throws Exception {
        DnsProviderAccount account = dnsProviderAccountMapper.selectById(task.getUpstreamAccountId());
        if (account == null) {
            throw new IllegalStateException("PowerDNS 账号不存在: " + task.getUpstreamAccountId());
        }
        ResolvedAddresses resolved = eAliasResolutionService.resolveTarget(task.getTargetDomain());
        if (resolved.isEmpty()) {
            task.setLastError("目标域名未解析到 A/AAAA 记录");
            eAliasUpdateTaskMapper.updateById(task);
            return false;
        }
        List<String> previousIpv4 = EAliasUtil.splitIps(task.getResolvedIpv4());
        List<String> previousIpv6 = EAliasUtil.splitIps(task.getResolvedIpv6());
        boolean changed = EAliasUtil.ipsChanged(previousIpv4, resolved.ipv4())
                || EAliasUtil.ipsChanged(previousIpv6, resolved.ipv6());
        if (!changed) {
            return false;
        }
        String rr = task.getUpstreamRr() == null || task.getUpstreamRr().isBlank()
                ? ("@".equals(task.getHostRecord()) ? "@" : task.getHostRecord())
                : task.getUpstreamRr();
        powerDnsService.replaceEAliasLuaRecords(
                account.getAccessKey(),
                account.getSecretKey(),
                task.getZoneName(),
                rr,
                resolved.ipv4(),
                resolved.ipv6(),
                task.getTtl() == null ? 600L : task.getTtl().longValue(),
                task.getStatus() != null && task.getStatus() == 1
        );
        task.setResolvedIpv4(EAliasUtil.joinIps(resolved.ipv4()));
        task.setResolvedIpv6(EAliasUtil.joinIps(resolved.ipv6()));
        task.setLastUpdateAt(LocalDateTime.now());
        task.setLastError(null);
        eAliasUpdateTaskMapper.updateById(task);
        log.info("[E-ALIAS] updated zone={} host={} target={} ipv4={} ipv6={}",
                task.getZoneName(), task.getHostRecord(), task.getTargetDomain(),
                task.getResolvedIpv4(), task.getResolvedIpv6());
        return true;
    }

    public void updateTaskStatus(String domainType, Long dnsRecordId, boolean enabled) {
        EAliasUpdateTask task = eAliasUpdateTaskMapper.selectOne(new LambdaQueryWrapper<EAliasUpdateTask>()
                .eq(EAliasUpdateTask::getDomainType, domainType)
                .eq(EAliasUpdateTask::getDnsRecordId, dnsRecordId));
        if (task == null) {
            return;
        }
        task.setStatus(enabled ? 1 : 0);
        eAliasUpdateTaskMapper.updateById(task);
    }

    private String trimError(String message) {
        if (message == null) {
            return null;
        }
        return message.length() > 480 ? message.substring(0, 480) : message;
    }
}
