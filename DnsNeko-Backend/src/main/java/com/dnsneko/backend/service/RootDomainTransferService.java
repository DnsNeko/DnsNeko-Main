package com.dnsneko.backend.service;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.dto.AdminRootDomainTransferExecuteRequest;
import com.dnsneko.backend.dto.AdminRootDomainTransferFinalizeRequest;
import com.dnsneko.backend.dto.AdminRootDomainTransferPreviewRequest;
import com.dnsneko.backend.entity.DnsProviderAccount;
import com.dnsneko.backend.entity.DnsRecord;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.DnsProviderAccountMapper;
import com.dnsneko.backend.mapper.DnsRecordMapper;
import com.dnsneko.backend.mapper.RootDomainMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.vo.AdminRootDomainTransferFailureVO;
import com.dnsneko.backend.vo.AdminRootDomainTransferInfoVO;
import com.dnsneko.backend.vo.AdminRootDomainTransferRecordMappingVO;
import com.dnsneko.backend.vo.AdminRootDomainTransferSnapshotVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RootDomainTransferService {

    private static final int TRANSFER_STATUS_NONE = 0;
    private static final int TRANSFER_STATUS_PENDING = 1;
    private static final int STEP_SELECT_TARGET = 1;
    private static final int STEP_PRE_TRANSFER_DONE = 3;

    private final RootDomainMapper rootDomainMapper;
    private final DnsProviderAccountMapper accountMapper;
    private final SubdomainMapper subdomainMapper;
    private final DnsRecordMapper dnsRecordMapper;
    private final AliyunDnsService aliyunDnsService;
    private final TencentCloudDnsService tencentCloudDnsService;
    private final PowerDnsService powerDnsService;
    private final RootDomainService rootDomainService;

    public AdminRootDomainTransferInfoVO preview(AdminRootDomainTransferPreviewRequest request) {
        RootDomain rootDomain = getRootDomain(request.getRootDomainId());
        if (rootDomain.getTransferStatus() != null && rootDomain.getTransferStatus() == TRANSFER_STATUS_PENDING) {
            return fromSnapshot(rootDomain);
        }
        DnsProviderAccount sourceAccount = getAccount(rootDomain.getAccountId(), "原DNS账号不存在");
        DnsProviderAccount targetAccount = getAccount(request.getTargetAccountId(), "目标DNS账号不存在");
        if (sourceAccount.getId().equals(targetAccount.getId())) {
            throw new BusinessException(400, "目标DNS账号不能与当前账号相同");
        }
        Long subdomainCount = subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getRootDomainId, rootDomain.getId()));
        List<Subdomain> subdomains = listSubdomains(rootDomain.getId());
        Long dnsRecordCount = countDnsRecords(subdomains);
        AdminRootDomainTransferInfoVO info = new AdminRootDomainTransferInfoVO();
        info.setStep(STEP_SELECT_TARGET);
        info.setTransferStatus(TRANSFER_STATUS_NONE);
        info.setRootDomainId(rootDomain.getId());
        info.setRootDomain(rootDomain.getDomain());
        info.setSourceAccountId(sourceAccount.getId());
        info.setSourceAccountName(sourceAccount.getName());
        info.setTargetAccountId(targetAccount.getId());
        info.setTargetAccountName(targetAccount.getName());
        info.setTargetAccountRootDomainCount(countRootDomains(targetAccount.getId()).intValue());
        info.setTargetDomainExists(checkTargetDomainExists(targetAccount, rootDomain.getDomain()));
        info.setSubdomainCount(subdomainCount == null ? 0L : subdomainCount);
        info.setDnsRecordCount(dnsRecordCount);
        info.setPrompt("仅迁移权威解析数据，迁移完成后需手动修改根域名NS");
        return info;
    }

    @Transactional(rollbackFor = Exception.class)
    public AdminRootDomainTransferInfoVO execute(AdminRootDomainTransferExecuteRequest request) {
        RootDomain rootDomain = getRootDomain(request.getRootDomainId());
        if (rootDomain.getTransferStatus() != null && rootDomain.getTransferStatus() == TRANSFER_STATUS_PENDING) {
            return fromSnapshot(rootDomain);
        }
        DnsProviderAccount sourceAccount = getAccount(rootDomain.getAccountId(), "原DNS账号不存在");
        DnsProviderAccount targetAccount = getAccount(request.getTargetAccountId(), "目标DNS账号不存在");
        if (sourceAccount.getId().equals(targetAccount.getId())) {
            throw new BusinessException(400, "目标DNS账号不能与当前账号相同");
        }
        boolean targetDomainExists = checkTargetDomainExists(targetAccount, rootDomain.getDomain());
        boolean targetDomainCreated = false;
        if (!targetDomainExists) {
            createTargetDomain(targetAccount, rootDomain.getDomain());
            targetDomainCreated = true;
        }

        List<Subdomain> subdomains = listSubdomains(rootDomain.getId());
        List<AdminRootDomainTransferRecordMappingVO> mappings = new ArrayList<>();
        List<AdminRootDomainTransferFailureVO> failures = new ArrayList<>();
        long successCount = 0L;
        long failedCount = 0L;

        for (Subdomain subdomain : subdomains) {
            List<DnsRecord> records = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                    .eq(DnsRecord::getSubdomainId, subdomain.getId())
                    .eq(DnsRecord::getDeleted, 0)
                    .orderByAsc(DnsRecord::getId));
            for (DnsRecord record : records) {
                String rr = buildFullRr(record, subdomain);
                try {
                    String newUpstreamRecordId = tryCreateRecordWithDuplicateHandling(targetAccount, rootDomain.getDomain(), rr, record);
                    AdminRootDomainTransferRecordMappingVO mapping = new AdminRootDomainTransferRecordMappingVO();
                    mapping.setRecordId(record.getId());
                    mapping.setSubdomainId(subdomain.getId());
                    mapping.setFullDomain(subdomain.getFullDomain());
                    mapping.setRr(rr);
                    mapping.setOldUpstreamRecordId(record.getUpstreamRecordId());
                    mapping.setNewUpstreamRecordId(newUpstreamRecordId);
                    mappings.add(mapping);
                    record.setUpstreamRecordId(newUpstreamRecordId);
                    record.setSyncStatus(1);
                    record.setSyncError(null);
                    dnsRecordMapper.updateById(record);
                    successCount++;
                } catch (Exception ex) {
                    log.error("Failed to transfer record {}: {}", record.getId(), ex.getMessage());
                    AdminRootDomainTransferFailureVO failure = new AdminRootDomainTransferFailureVO();
                    failure.setRecordId(record.getId());
                    failure.setFullDomain(subdomain.getFullDomain());
                    failure.setRr(rr);
                    failure.setType(record.getRecordType());
                    failure.setLine(record.getLine());
                    failure.setValue(record.getRecordValue());
                    failure.setReason(ex.getMessage());
                    failures.add(failure);
                    failedCount++;
                }
            }
        }

        rootDomain.setAccountId(targetAccount.getId());
        rootDomainMapper.updateById(rootDomain);
        rootDomainService.refreshProviderInfo(rootDomain.getId());
        rootDomain = getRootDomain(rootDomain.getId());
        rootDomain.setTransferStatus(TRANSFER_STATUS_PENDING);
        AdminRootDomainTransferSnapshotVO snapshot = new AdminRootDomainTransferSnapshotVO();
        snapshot.setStep(STEP_PRE_TRANSFER_DONE);
        snapshot.setRootDomainId(rootDomain.getId());
        snapshot.setRootDomain(rootDomain.getDomain());
        snapshot.setSourceAccountId(sourceAccount.getId());
        snapshot.setSourceAccountName(sourceAccount.getName());
        snapshot.setTargetAccountId(targetAccount.getId());
        snapshot.setTargetAccountName(targetAccount.getName());
        snapshot.setTargetDomainExists(targetDomainExists);
        snapshot.setTargetDomainCreated(targetDomainCreated);
        snapshot.setSubdomainCount((long) subdomains.size());
        snapshot.setDnsRecordCount(successCount + failedCount);
        snapshot.setSuccessCount(successCount);
        snapshot.setFailedCount(failedCount);
        snapshot.setFailures(failures);
        snapshot.setRecordMappings(mappings);
        rootDomain.setTransferSnapshot(JSONUtil.toJsonStr(snapshot));
        rootDomainMapper.updateById(rootDomain);
        return fromSnapshot(rootDomain);
    }

    @Transactional(rollbackFor = Exception.class)
    public AdminRootDomainTransferInfoVO finalizeTransfer(AdminRootDomainTransferFinalizeRequest request) {
        RootDomain rootDomain = getRootDomain(request.getRootDomainId());
        if (rootDomain.getTransferStatus() == null || rootDomain.getTransferStatus() != TRANSFER_STATUS_PENDING) {
            throw new BusinessException(400, "当前根域名没有待完成的转移操作");
        }
        AdminRootDomainTransferSnapshotVO snapshot = parseSnapshot(rootDomain);
        String action = request.getAction() == null ? "" : request.getAction().trim();
        DnsProviderAccount sourceAccount = getAccount(snapshot.getSourceAccountId(), "原DNS账号不存在");
        DnsProviderAccount targetAccount = getAccount(snapshot.getTargetAccountId(), "目标DNS账号不存在");
        if ("keep".equalsIgnoreCase(action)) {
            clearTransferState(rootDomain);
            return buildFinalizeResult(snapshot, "已保留原账号下DNS记录并完成转移");
        }
        if ("pause".equalsIgnoreCase(action)) {
            return fromSnapshot(rootDomain);
        }
        if ("delete_source".equalsIgnoreCase(action)) {
            deleteSourceRecords(sourceAccount, snapshot);
            clearTransferState(rootDomain);
            return buildFinalizeResult(snapshot, "已删除原账号下DNS记录并完成转移");
        }
        if ("rollback".equalsIgnoreCase(action)) {
            rollbackTransfer(rootDomain, sourceAccount, targetAccount, snapshot);
            return buildFinalizeResult(snapshot, "已撤销转移操作");
        }
        throw new BusinessException(400, "不支持的转移后续操作");
    }

    private AdminRootDomainTransferInfoVO fromSnapshot(RootDomain rootDomain) {
        AdminRootDomainTransferSnapshotVO snapshot = parseSnapshot(rootDomain);
        AdminRootDomainTransferInfoVO info = new AdminRootDomainTransferInfoVO();
        info.setStep(snapshot.getStep());
        info.setTransferStatus(rootDomain.getTransferStatus());
        info.setRootDomainId(snapshot.getRootDomainId());
        info.setRootDomain(snapshot.getRootDomain());
        info.setSourceAccountId(snapshot.getSourceAccountId());
        info.setSourceAccountName(snapshot.getSourceAccountName());
        info.setTargetAccountId(snapshot.getTargetAccountId());
        info.setTargetAccountName(snapshot.getTargetAccountName());
        info.setTargetDomainExists(snapshot.getTargetDomainExists());
        info.setTargetDomainCreated(snapshot.getTargetDomainCreated());
        info.setSubdomainCount(snapshot.getSubdomainCount());
        info.setDnsRecordCount(snapshot.getDnsRecordCount());
        info.setSuccessCount(snapshot.getSuccessCount());
        info.setFailedCount(snapshot.getFailedCount());
        info.setFailures(snapshot.getFailures());
        info.setPrompt("仅迁移权威解析数据，迁移完成后需手动修改根域名NS");
        info.setAvailableActions(Arrays.asList("delete_source", "keep", "rollback", "pause"));
        return info;
    }

    private AdminRootDomainTransferInfoVO buildFinalizeResult(AdminRootDomainTransferSnapshotVO snapshot, String prompt) {
        AdminRootDomainTransferInfoVO info = new AdminRootDomainTransferInfoVO();
        info.setStep(snapshot.getStep());
        info.setTransferStatus(TRANSFER_STATUS_NONE);
        info.setRootDomainId(snapshot.getRootDomainId());
        info.setRootDomain(snapshot.getRootDomain());
        info.setSourceAccountId(snapshot.getSourceAccountId());
        info.setSourceAccountName(snapshot.getSourceAccountName());
        info.setTargetAccountId(snapshot.getTargetAccountId());
        info.setTargetAccountName(snapshot.getTargetAccountName());
        info.setTargetDomainExists(snapshot.getTargetDomainExists());
        info.setTargetDomainCreated(snapshot.getTargetDomainCreated());
        info.setSubdomainCount(snapshot.getSubdomainCount());
        info.setDnsRecordCount(snapshot.getDnsRecordCount());
        info.setSuccessCount(snapshot.getSuccessCount());
        info.setFailedCount(snapshot.getFailedCount());
        info.setFailures(snapshot.getFailures());
        info.setPrompt(prompt);
        return info;
    }

    private void clearTransferState(RootDomain rootDomain) {
        rootDomain.setTransferStatus(TRANSFER_STATUS_NONE);
        rootDomain.setTransferSnapshot(null);
        rootDomainMapper.updateById(rootDomain);
    }

    private void deleteSourceRecords(DnsProviderAccount sourceAccount, AdminRootDomainTransferSnapshotVO snapshot) {
        for (AdminRootDomainTransferRecordMappingVO mapping : snapshot.getRecordMappings()) {
            if (mapping.getOldUpstreamRecordId() == null || mapping.getOldUpstreamRecordId().isBlank()) {
                continue;
            }
            try {
                deleteTargetRecord(sourceAccount, snapshot.getRootDomain(), mapping.getOldUpstreamRecordId());
            } catch (Exception ex) {
                log.error("Failed to delete source upstream record {}: {}", mapping.getOldUpstreamRecordId(), ex.getMessage());
            }
        }
    }

    private void rollbackTransfer(RootDomain rootDomain,
                                  DnsProviderAccount sourceAccount,
                                  DnsProviderAccount targetAccount,
                                  AdminRootDomainTransferSnapshotVO snapshot) {
        for (AdminRootDomainTransferRecordMappingVO mapping : snapshot.getRecordMappings()) {
            if (mapping.getNewUpstreamRecordId() != null && !mapping.getNewUpstreamRecordId().isBlank()) {
                try {
                    deleteTargetRecord(targetAccount, snapshot.getRootDomain(), mapping.getNewUpstreamRecordId());
                } catch (Exception ex) {
                    log.error("Failed to delete target upstream record {} during rollback: {}", mapping.getNewUpstreamRecordId(), ex.getMessage());
                }
            }
            DnsRecord record = dnsRecordMapper.selectById(mapping.getRecordId());
            if (record != null) {
                record.setUpstreamRecordId(mapping.getOldUpstreamRecordId());
                record.setSyncStatus(mapping.getOldUpstreamRecordId() == null || mapping.getOldUpstreamRecordId().isBlank() ? 0 : 1);
                record.setSyncError(null);
                dnsRecordMapper.updateById(record);
            }
        }
        rootDomain.setAccountId(sourceAccount.getId());
        rootDomainMapper.updateById(rootDomain);
        rootDomainService.refreshProviderInfo(rootDomain.getId());
        rootDomain = getRootDomain(rootDomain.getId());
        clearTransferState(rootDomain);
    }

    private AdminRootDomainTransferSnapshotVO parseSnapshot(RootDomain rootDomain) {
        if (rootDomain.getTransferSnapshot() == null || rootDomain.getTransferSnapshot().isBlank()) {
            throw new BusinessException(500, "转移快照不存在");
        }
        return JSONUtil.toBean(rootDomain.getTransferSnapshot(), AdminRootDomainTransferSnapshotVO.class);
    }

    private RootDomain getRootDomain(Long rootDomainId) {
        RootDomain rootDomain = rootDomainMapper.selectById(rootDomainId);
        if (rootDomain == null) {
            throw new BusinessException(404, "根域名不存在");
        }
        return rootDomain;
    }

    private DnsProviderAccount getAccount(Long accountId, String message) {
        DnsProviderAccount account = accountMapper.selectById(accountId);
        if (account == null) {
            throw new BusinessException(404, message);
        }
        return account;
    }

    private List<Subdomain> listSubdomains(Long rootDomainId) {
        return subdomainMapper.selectList(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getRootDomainId, rootDomainId)
                .orderByAsc(Subdomain::getId));
    }

    private Long countDnsRecords(List<Subdomain> subdomains) {
        if (subdomains == null || subdomains.isEmpty()) {
            return 0L;
        }
        List<Long> subdomainIds = subdomains.stream().map(Subdomain::getId).toList();
        return dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>()
                .in(DnsRecord::getSubdomainId, subdomainIds)
                .eq(DnsRecord::getDeleted, 0));
    }

    private Long countRootDomains(Long accountId) {
        return rootDomainMapper.selectCount(new LambdaQueryWrapper<RootDomain>()
                .eq(RootDomain::getAccountId, accountId));
    }

    private boolean checkTargetDomainExists(DnsProviderAccount account, String domain) {
        try {
            if ("tencentcloud".equalsIgnoreCase(account.getProvider())) {
                return tencentCloudDnsService.domainExists(account.getAccessKey(), account.getSecretKey(), domain);
            }
            if ("powerdns".equalsIgnoreCase(account.getProvider())) {
                return powerDnsService.domainExists(account.getAccessKey(), account.getSecretKey(), domain);
            }
            return aliyunDnsService.domainExists(account.getAccessKey(), account.getSecretKey(), domain);
        } catch (Exception ex) {
            throw new BusinessException(500, "检查目标账号域名状态失败: " + ex.getMessage());
        }
    }

    private void createTargetDomain(DnsProviderAccount account, String domain) {
        try {
            if ("tencentcloud".equalsIgnoreCase(account.getProvider())) {
                tencentCloudDnsService.addDomain(account.getAccessKey(), account.getSecretKey(), domain);
                return;
            }
            if ("powerdns".equalsIgnoreCase(account.getProvider())) {
                powerDnsService.addDomain(account.getAccessKey(), account.getSecretKey(), domain);
                return;
            }
            aliyunDnsService.addDomain(account.getAccessKey(), account.getSecretKey(), domain);
        } catch (Exception ex) {
            throw new BusinessException(500, "在目标账号添加根域名失败: " + ex.getMessage());
        }
    }

    private String tryCreateRecordWithDuplicateHandling(DnsProviderAccount account, String domain, String rr, DnsRecord record) throws Exception {
        try {
            return createRecord(account, domain, rr, record);
        } catch (Exception ex) {
            String message = ex.getMessage() == null ? "" : ex.getMessage();
            if (!isDuplicateRecordError(message)) {
                throw ex;
            }
            String existingRecordId = findExistingRecordId(account, domain, rr, record);
            if (existingRecordId == null || existingRecordId.isBlank()) {
                throw ex;
            }
            deleteTargetRecord(account, domain, existingRecordId);
            return createRecord(account, domain, rr, record);
        }
    }

    private String createRecord(DnsProviderAccount account, String domain, String rr, DnsRecord record) throws Exception {
        String targetLine = record.getLine();
        if ("powerdns".equalsIgnoreCase(account.getProvider())) {
            targetLine = "default";
        }
        if ("tencentcloud".equalsIgnoreCase(account.getProvider())) {
            return tencentCloudDnsService.addDomainRecord(
                    account.getAccessKey(),
                    account.getSecretKey(),
                    domain,
                    rr,
                    record.getRecordType(),
                    record.getRecordValue(),
                    Long.valueOf(record.getTtl()),
                    record.getPriority(),
                    targetLine
            );
        }
        if ("powerdns".equalsIgnoreCase(account.getProvider())) {
            return powerDnsService.addDomainRecord(
                    account.getAccessKey(),
                    account.getSecretKey(),
                    domain,
                    rr,
                    record.getRecordType(),
                    record.getRecordValue(),
                    Long.valueOf(record.getTtl()),
                    record.getPriority(),
                    targetLine
            );
        }
        return aliyunDnsService.addDomainRecord(
                account.getAccessKey(),
                account.getSecretKey(),
                domain,
                rr,
                record.getRecordType(),
                record.getRecordValue(),
                Long.valueOf(record.getTtl()),
                record.getPriority(),
                targetLine
        );
    }

    private String findExistingRecordId(DnsProviderAccount account, String domain, String rr, DnsRecord record) throws Exception {
        String targetLine = record.getLine();
        if ("powerdns".equalsIgnoreCase(account.getProvider())) {
            targetLine = "default";
        }
        if ("tencentcloud".equalsIgnoreCase(account.getProvider())) {
            return tencentCloudDnsService.findExistingRecordId(
                    account.getAccessKey(),
                    account.getSecretKey(),
                    domain,
                    rr,
                    record.getRecordType(),
                    record.getRecordValue(),
                    targetLine
            );
        }
        if ("powerdns".equalsIgnoreCase(account.getProvider())) {
            return powerDnsService.findExistingRecordId(
                    account.getAccessKey(),
                    account.getSecretKey(),
                    domain,
                    rr,
                    record.getRecordType(),
                    record.getRecordValue(),
                    targetLine
            );
        }
        return aliyunDnsService.findExistingRecordId(
                account.getAccessKey(),
                account.getSecretKey(),
                domain,
                rr,
                record.getRecordType(),
                record.getRecordValue(),
                targetLine
        );
    }

    private void deleteTargetRecord(DnsProviderAccount account, String domain, String recordId) throws Exception {
        if ("tencentcloud".equalsIgnoreCase(account.getProvider())) {
            tencentCloudDnsService.deleteDomainRecord(account.getAccessKey(), account.getSecretKey(), domain, recordId);
            return;
        }
        if ("powerdns".equalsIgnoreCase(account.getProvider())) {
            powerDnsService.deleteDomainRecord(account.getAccessKey(), account.getSecretKey(), domain, recordId);
            return;
        }
        aliyunDnsService.deleteDomainRecord(account.getAccessKey(), account.getSecretKey(), recordId);
    }

    private boolean isDuplicateRecordError(String message) {
        String normalized = message == null ? "" : message.toLowerCase();
        return normalized.contains("domainrecordexist")
                || normalized.contains("record already exists")
                || normalized.contains("duplicate")
                || normalized.contains("rr重复")
                || normalized.contains("解析记录已经存在");
    }

    private String buildFullRr(DnsRecord record, Subdomain subdomain) {
        if ("@".equals(record.getHostRecord())) {
            return subdomain.getSubdomain();
        }
        return record.getHostRecord() + "." + subdomain.getSubdomain();
    }
}
