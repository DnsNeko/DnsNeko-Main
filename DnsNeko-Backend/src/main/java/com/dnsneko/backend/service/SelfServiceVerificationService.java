package com.dnsneko.backend.service;

import com.aliyun.alidns20150109.models.GetTxtRecordForVerifyResponseBody;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.constant.DomainStatusConstants;
import com.dnsneko.backend.dto.SelfServiceVerificationCreateRequest;
import com.dnsneko.backend.dto.SelfServiceVerificationValidateRequest;
import com.dnsneko.backend.entity.DnsProviderAccount;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.DnsProviderAccountMapper;
import com.dnsneko.backend.mapper.RootDomainMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.vo.SelfServiceVerificationFlowVO;
import com.dnsneko.backend.vo.SelfServiceVerificationProjectVO;
import com.dnsneko.backend.vo.SelfServiceVerificationStatusVO;
import com.dnsneko.backend.vo.SelfServiceVerificationTxtRecordVO;
import com.dnsneko.backend.vo.SelfServiceVerificationValidationVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tencentcloudapi.common.exception.TencentCloudSDKException;
import com.tencentcloudapi.dnspod.v20210323.models.CreateSubdomainValidateTXTValueResponse;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.concurrent.Executor;

@Slf4j
@Service
@RequiredArgsConstructor
public class SelfServiceVerificationService {

    private static final String PURPOSE_SUBDOMAIN_ADD = "third_party_subdomain_add";
    private static final String PLATFORM_TENCENT = "tencentcloud";
    private static final String PLATFORM_ALIYUN = "aliyun";
    private static final String PLATFORM_VERCEL = "vercel";
    private static final String PROVIDER_POWERDNS = "powerdns";
    private static final String USER_FLOW_KEY_PREFIX = "self-service-verification:user:";
    private static final String FLOW_KEY_PREFIX = "self-service-verification:flow:";
    private static final String RUNNING_COUNT_KEY = "self-service-verification:running-count";
    private static final int MAX_RUNNING_FLOWS = 20;
    private static final int MAX_TXT_RECORDS_PER_PREFIX = 20;
    private static final int VERCEL_VERIFY_MAX_ATTEMPTS = 8;
    private static final int VERCEL_VERIFY_INTERVAL_SECONDS = 30;
    /**
     * Vercel 等流程允许的额外子层级数量（不含原本属于账号的全域名层级）。
     * 例如 zh.kg 下的 xxx.zh.kg 允许再追加最多 2 段，得到 xxx.xxx.xxx.zh.kg。
     */
    private static final int VERCEL_MAX_EXTRA_LABELS = 2;
    private static final Duration FLOW_TTL = Duration.ofHours(2);
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SubdomainMapper subdomainMapper;
    private final RootDomainMapper rootDomainMapper;
    private final DnsProviderAccountMapper dnsProviderAccountMapper;
    private final TencentCloudDnsService tencentCloudDnsService;
    private final AliyunDnsService aliyunDnsService;
    private final PowerDnsService powerDnsService;
    private final VercelService vercelService;
    private final StringRedisTemplate stringRedisTemplate;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;
    private final SystemConfigService systemConfigService;
    private final UserUnlockService userUnlockService;
    @Qualifier("taskExecutor")
    private final Executor taskExecutor;

    private void ensureFeatureEnabled() {
        if (!"true".equalsIgnoreCase(systemConfigService.getConfigValue("self_service_verification_enabled"))) {
            throw new BusinessException(403, "自助验证功能暂未开放");
        }
    }

    private void ensureUserUnlocked(Long userId) {
        if (!userUnlockService.isSelfVerificationUnlocked(userId)) {
            throw new BusinessException(403, "自助验证功能未解锁，请前往 Stars 商店购买解锁");
        }
    }

    private void ensureAccess(Long userId) {
        ensureFeatureEnabled();
        ensureUserUnlocked(userId);
    }

    public SelfServiceVerificationStatusVO getStatus(Long userId) {
        SelfServiceVerificationStatusVO vo = new SelfServiceVerificationStatusVO();
        vo.setFeatureEnabled("true".equalsIgnoreCase(systemConfigService.getConfigValue("self_service_verification_enabled")));
        vo.setUnlocked(userUnlockService.isSelfVerificationUnlocked(userId));
        return vo;
    }

    public SelfServiceVerificationValidationVO validate(SelfServiceVerificationValidateRequest request, Long userId) {
        ensureAccess(userId);
        validatePurposeAndPlatform(request.getPurpose(), request.getPlatform());
        assertCredentialsPresent(request.getPlatform(), request.getAccessKey(), request.getSecretKey());
        ResolvedTarget target = resolveTarget(request.getPlatform(), request.getDomainId(), request.getCustomDomain(), userId);

        SelfServiceVerificationValidationVO vo = new SelfServiceVerificationValidationVO();
        vo.setDomain(target.fullDomain());
        vo.setPlatform(request.getPlatform());
        vo.setPlatformName(platformName(request.getPlatform()));
        vo.setManageUrl(manageUrl(request.getPlatform()));

        if (PLATFORM_VERCEL.equals(request.getPlatform())) {
            List<SelfServiceVerificationProjectVO> projects = listVercelProjects(request.getSecretKey());
            vo.setProjects(projects);
            vo.setRequiresProjectSelection(true);
            return vo;
        }

        SelfServiceVerificationTxtRecordVO txtRecord = fetchTxtRecord(request.getPlatform(), request.getAccessKey(), request.getSecretKey(), target.fullDomain());
        vo.setTxtRecord(txtRecord);
        vo.setRequiresProjectSelection(false);
        return vo;
    }

    public SelfServiceVerificationFlowVO create(SelfServiceVerificationCreateRequest request, Long userId) {
        ensureAccess(userId);
        validatePurposeAndPlatform(request.getPurpose(), request.getPlatform());
        assertCredentialsPresent(request.getPlatform(), request.getAccessKey(), request.getSecretKey());
        if (PLATFORM_VERCEL.equals(request.getPlatform()) && (request.getProjectId() == null || request.getProjectId().isBlank())) {
            throw new BusinessException(400, "请选择 Vercel 项目");
        }
        ResolvedTarget target = resolveTarget(request.getPlatform(), request.getDomainId(), request.getCustomDomain(), userId);
        String userKey = USER_FLOW_KEY_PREFIX + userId;
        Boolean locked = stringRedisTemplate.opsForValue().setIfAbsent(userKey, "LOCKING", FLOW_TTL);
        if (!Boolean.TRUE.equals(locked)) {
            throw new BusinessException(400, "同一账号同一时间只能创建一个验证流程");
        }
        Long running = stringRedisTemplate.opsForValue().increment(RUNNING_COUNT_KEY);
        stringRedisTemplate.expire(RUNNING_COUNT_KEY, FLOW_TTL);
        if (running != null && running > MAX_RUNNING_FLOWS) {
            stringRedisTemplate.opsForValue().decrement(RUNNING_COUNT_KEY);
            stringRedisTemplate.delete(userKey);
            throw new BusinessException(429, "当前使用人数较多，请稍后重试");
        }
        FlowState state = FlowState.create(userId, target.parentSubdomain(), target.fullDomain(), request);
        saveState(state);
        taskExecutor.execute(() -> runFlow(state));
        return toVO(state);
    }

    public SelfServiceVerificationFlowVO current(Long userId) {
        ensureAccess(userId);
        String flowId = stringRedisTemplate.opsForValue().get(USER_FLOW_KEY_PREFIX + userId);
        if (flowId == null || flowId.isBlank() || "LOCKING".equals(flowId)) {
            return null;
        }
        FlowState state = loadState(flowId);
        if (state == null || !userId.equals(state.getUserId())) {
            return null;
        }
        return toVO(state);
    }

    public SelfServiceVerificationFlowVO getFlow(String flowId, Long userId) {
        ensureAccess(userId);
        FlowState state = loadState(flowId);
        if (state == null || !userId.equals(state.getUserId())) {
            throw new BusinessException(404, "流程不存在或已过期");
        }
        return toVO(state);
    }

    public void cancel(String flowId, Long userId) {
        ensureAccess(userId);
        FlowState state = loadState(flowId);
        if (state == null || !userId.equals(state.getUserId())) {
            throw new BusinessException(404, "流程不存在或已过期");
        }
        if (isFinished(state.getStatus())) {
            throw new BusinessException(400, "流程已结束，无法中断");
        }
        state.setCancelRequested(true);
        state.setStatus("cancelled");
        state.setStep(4);
        state.setProgress(100);
        state.setMessage("流程已手动中断");
        state.setUpdatedAt(now());
        cleanupTxtRecord(state);
        saveState(state);
        releaseFlow(state);
    }

    public List<SelfServiceVerificationFlowVO> normalDomains(Long userId) {
        ensureAccess(userId);
        List<Subdomain> subdomains = subdomainMapper.selectList(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getUserId, userId)
                .eq(Subdomain::getStatus, DomainStatusConstants.NORMAL)
                .orderByDesc(Subdomain::getId));
        if (subdomains.isEmpty()) {
            return List.of();
        }
        Set<Long> rootIds = subdomains.stream()
                .map(Subdomain::getRootDomainId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        Map<Long, RootDomain> rootById = rootDomainMapper.selectBatchIds(rootIds).stream()
                .collect(Collectors.toMap(RootDomain::getId, Function.identity(), (a, b) -> a));
        return subdomains.stream()
                .map(item -> {
                    SelfServiceVerificationFlowVO vo = new SelfServiceVerificationFlowVO();
                    vo.setDomainId(item.getId());
                    vo.setDomain(item.getFullDomain());
                    vo.setSelfServiceVerificationAllowed(
                            isRootAllowSelfServiceVerification(rootById.get(item.getRootDomainId())));
                    return vo;
                })
                .toList();
    }

    private void runFlow(FlowState state) {
        try {
            if (PLATFORM_VERCEL.equals(state.getPlatform())) {
                runVercelFlow(state);
                return;
            }
            runStandardFlow(state);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            failFlow(state, "流程执行被中断");
        } catch (CancelledFlowException e) {
            cleanupTxtRecord(state);
            state.setStatus("cancelled");
            state.setStep(4);
            state.setProgress(100);
            state.setMessage("流程已手动中断");
            state.setUpdatedAt(now());
            saveState(state);
        } catch (Exception e) {
            log.error("自助验证流程失败 flowId={}: {}", state.getFlowId(), e.getMessage(), e);
            cleanupTxtRecord(state);
            failFlow(state, e.getMessage());
            notifyResult(state, false);
        } finally {
            releaseFlow(state);
        }
    }

    private void runStandardFlow(FlowState state) throws Exception {
        updateProgress(state, "running", 3, 10, "正在重新获取第三方平台验证记录");
        SelfServiceVerificationTxtRecordVO txtRecord = fetchTxtRecord(state.getPlatform(), state.getAccessKey(), state.getSecretKey(), state.getDomain());
        state.setTxtDomain(txtRecord.getDomain());
        state.setTxtRr(txtRecord.getRr());
        state.setTxtType(txtRecord.getType());
        state.setTxtValue(txtRecord.getValue());
        saveState(state);
        assertNotCancelled(state);
        updateProgress(state, "running", 3, 25, "正在添加根域名验证 TXT 记录");
        addRootTxtRecord(state);
        assertNotCancelled(state);
        updateProgress(state, "running", 3, 45, "验证记录已添加，等待 DNS 生效");
        sleepWithCancel(state, 30);
        for (int attempt = 1; attempt <= 3; attempt++) {
            assertNotCancelled(state);
            updateProgress(state, "running", 3, 55 + attempt * 10, "正在向第三方平台创建域名添加流程（第 " + attempt + " 次）");
            try {
                addThirdPartyDomain(state);
                cleanupTxtRecord(state);
                updateProgress(state, "success", 4, 100, "添加成功，需手动前往" + state.getPlatformName() + "平台域名管理页面完成后续 NS 记录接入即可使用");
                notifyResult(state, true);
                return;
            } catch (Exception e) {
                state.setErrorMessage(e.getMessage());
                saveState(state);
                if (attempt >= 3) {
                    throw e;
                }
                updateProgress(state, "running", 3, 65 + attempt * 10, "第三方平台暂未验证通过，60 秒后自动重试");
                sleepWithCancel(state, 60);
            }
        }
    }

    private void runVercelFlow(FlowState state) throws Exception {
        updateProgress(state, "running", 3, 10, "正在向 Vercel 项目添加域名");
        VercelService.VercelDomainResult addResult = vercelService.addProjectDomain(state.getSecretKey(), state.getProjectId(), state.getDomain());
        VercelService.VercelVerificationChallenge txtChallenge = pickTxtChallenge(addResult);

        if (addResult.isVerified() || txtChallenge == null) {
            state.setTxtVerificationTriggered(false);
            saveState(state);
            updateProgress(state, "success", 4, 100,
                    "添加成功，请前往 Vercel 项目管理页面手动添加 CNAME / A 记录完成接入");
            notifyResult(state, true);
            return;
        }

        state.setTxtVerificationTriggered(true);
        RootDomain rootDomain = loadRootDomain(state);
        String txtRr = computeTxtRr(txtChallenge.getDomain(), rootDomain.getDomain());
        state.setTxtDomain(txtChallenge.getDomain());
        state.setTxtRr(txtRr);
        state.setTxtType(txtChallenge.getType() == null ? "TXT" : txtChallenge.getType());
        state.setTxtValue(txtChallenge.getValue());
        saveState(state);
        assertNotCancelled(state);

        updateProgress(state, "running", 3, 30, "Vercel 触发 TXT 验证，正在添加根域名验证记录");
        addRootTxtRecord(state);
        assertNotCancelled(state);
        updateProgress(state, "running", 3, 45, "验证记录已添加，等待 Vercel 校验生效");
        sleepWithCancel(state, VERCEL_VERIFY_INTERVAL_SECONDS);

        for (int attempt = 1; attempt <= VERCEL_VERIFY_MAX_ATTEMPTS; attempt++) {
            assertNotCancelled(state);
            int progress = Math.min(95, 50 + attempt * 5);
            updateProgress(state, "running", 3, progress, "正在请求 Vercel 校验域名（第 " + attempt + " / " + VERCEL_VERIFY_MAX_ATTEMPTS + " 次）");
            try {
                VercelService.VercelDomainResult verifyResult = vercelService.verifyProjectDomain(state.getSecretKey(), state.getProjectId(), state.getDomain());
                if (verifyResult.isVerified()) {
                    cleanupTxtRecord(state);
                    updateProgress(state, "success", 4, 100,
                            "添加成功，请前往 Vercel 项目管理页面手动添加 CNAME / A 记录完成接入");
                    notifyResult(state, true);
                    return;
                }
                state.setErrorMessage("Vercel 暂未验证通过，等待重试");
                saveState(state);
            } catch (BusinessException e) {
                state.setErrorMessage(e.getMessage());
                saveState(state);
            } catch (Exception e) {
                state.setErrorMessage(e.getMessage());
                saveState(state);
            }
            if (attempt < VERCEL_VERIFY_MAX_ATTEMPTS) {
                sleepWithCancel(state, VERCEL_VERIFY_INTERVAL_SECONDS);
            }
        }
        throw new BusinessException(500, "Vercel 多次验证均未通过，请稍后重试或检查域名状态");
    }

    private VercelService.VercelVerificationChallenge pickTxtChallenge(VercelService.VercelDomainResult result) {
        if (result == null || result.getVerification() == null) {
            return null;
        }
        for (VercelService.VercelVerificationChallenge item : result.getVerification()) {
            if (item == null) continue;
            String type = item.getType();
            if (type != null && "TXT".equalsIgnoreCase(type) && item.getDomain() != null && item.getValue() != null) {
                return item;
            }
        }
        return null;
    }

    private String computeTxtRr(String txtDomain, String rootDomain) {
        if (txtDomain == null || rootDomain == null) {
            throw new BusinessException(500, "Vercel 验证记录信息缺失");
        }
        String trimmed = txtDomain.endsWith(".") ? txtDomain.substring(0, txtDomain.length() - 1) : txtDomain;
        String rootLower = rootDomain.toLowerCase();
        String trimmedLower = trimmed.toLowerCase();
        if (trimmedLower.equals(rootLower)) {
            return "@";
        }
        if (trimmedLower.endsWith("." + rootLower)) {
            return trimmed.substring(0, trimmed.length() - rootLower.length() - 1);
        }
        throw new BusinessException(500, "无法解析 Vercel 验证记录的根域名归属");
    }

    private void addRootTxtRecord(FlowState state) throws Exception {
        RootDomain rootDomain = loadRootDomain(state);
        DnsProviderAccount account = loadDnsAccount(rootDomain);
        int samePrefixTxtCount = countSamePrefixTxtRecords(account, rootDomain, state);
        if (samePrefixTxtCount >= MAX_TXT_RECORDS_PER_PREFIX) {
            throw new BusinessException(429, "当前用户过多，请稍后重试");
        }
        String recordId;
        if (PLATFORM_TENCENT.equalsIgnoreCase(account.getProvider())) {
            recordId = tencentCloudDnsService.addDomainRecord(account.getAccessKey(), account.getSecretKey(), rootDomain.getDomain(), state.getTxtRr(), "TXT", state.getTxtValue(), 600L, null, "default");
        } else if (PROVIDER_POWERDNS.equalsIgnoreCase(account.getProvider())) {
            recordId = powerDnsService.addDomainRecord(account.getAccessKey(), account.getSecretKey(), rootDomain.getDomain(), state.getTxtRr(), "TXT", state.getTxtValue(), 600L, null, "default");
        } else {
            recordId = aliyunDnsService.addDomainRecord(account.getAccessKey(), account.getSecretKey(), rootDomain.getDomain(), state.getTxtRr(), "TXT", state.getTxtValue(), 600L, null, "default");
        }
        state.setRootTxtRecordId(recordId);
        saveState(state);
    }

    private int countSamePrefixTxtRecords(DnsProviderAccount account, RootDomain rootDomain, FlowState state) throws Exception {
        if (PLATFORM_TENCENT.equalsIgnoreCase(account.getProvider())) {
            return tencentCloudDnsService.countRecordsByPrefix(account.getAccessKey(), account.getSecretKey(), rootDomain.getDomain(), state.getTxtRr(), "TXT");
        } else if (PROVIDER_POWERDNS.equalsIgnoreCase(account.getProvider())) {
            return powerDnsService.countRecordsByPrefix(account.getAccessKey(), account.getSecretKey(), rootDomain.getDomain(), state.getTxtRr(), "TXT");
        }
        return aliyunDnsService.countRecordsByPrefix(account.getAccessKey(), account.getSecretKey(), rootDomain.getDomain(), state.getTxtRr(), "TXT");
    }

    private void addThirdPartyDomain(FlowState state) throws Exception {
        if (PLATFORM_TENCENT.equals(state.getPlatform())) {
            try {
                tencentCloudDnsService.describeSubdomainValidateStatus(state.getAccessKey(), state.getSecretKey(), state.getDomain());
            } catch (TencentCloudSDKException e) {
                throw new BusinessException(500, e.getMessage());
            }
            tencentCloudDnsService.addDomainZone(state.getAccessKey(), state.getSecretKey(), state.getDomain(), false);
            return;
        }
        aliyunDnsService.addDomain(state.getAccessKey(), state.getSecretKey(), state.getDomain());
    }

    private void cleanupTxtRecord(FlowState state) {
        if (state.getRootTxtRecordId() == null || state.getRootTxtRecordId().isBlank()) {
            return;
        }
        try {
            RootDomain rootDomain = loadRootDomain(state);
            DnsProviderAccount account = loadDnsAccount(rootDomain);
            if (PLATFORM_TENCENT.equalsIgnoreCase(account.getProvider())) {
                tencentCloudDnsService.deleteDomainRecord(account.getAccessKey(), account.getSecretKey(), rootDomain.getDomain(), state.getRootTxtRecordId());
            } else if (PROVIDER_POWERDNS.equalsIgnoreCase(account.getProvider())) {
                powerDnsService.deleteDomainRecord(account.getAccessKey(), account.getSecretKey(), rootDomain.getDomain(), state.getRootTxtRecordId());
            } else {
                aliyunDnsService.deleteDomainRecord(account.getAccessKey(), account.getSecretKey(), state.getRootTxtRecordId());
            }
            state.setRootTxtRecordId(null);
            saveState(state);
        } catch (Exception e) {
            log.warn("清理自助验证 TXT 记录失败 flowId={} recordId={}: {}", state.getFlowId(), state.getRootTxtRecordId(), e.getMessage());
        }
    }

    private List<SelfServiceVerificationProjectVO> listVercelProjects(String token) {
        try {
            return vercelService.listProjects(token).stream()
                    .map(p -> {
                        SelfServiceVerificationProjectVO vo = new SelfServiceVerificationProjectVO();
                        vo.setId(p.getId());
                        vo.setName(p.getName());
                        return vo;
                    })
                    .toList();
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(400, "授权验证失败：" + e.getMessage());
        }
    }

    private SelfServiceVerificationTxtRecordVO fetchTxtRecord(String platform, String accessKey, String secretKey, String domain) {
        try {
            SelfServiceVerificationTxtRecordVO vo = new SelfServiceVerificationTxtRecordVO();
            if (PLATFORM_TENCENT.equals(platform)) {
                CreateSubdomainValidateTXTValueResponse response = tencentCloudDnsService.createSubdomainValidateTxtValue(accessKey, secretKey, domain);
                vo.setDomain(response.getDomain());
                vo.setRr(response.getSubdomain());
                vo.setType(response.getRecordType());
                vo.setValue(response.getValue());
                vo.setParentDomain(response.getParentDomain());
                return vo;
            }
            GetTxtRecordForVerifyResponseBody response = aliyunDnsService.getTxtRecordForVerify(accessKey, secretKey, domain);
            vo.setDomain(response.getDomainName());
            vo.setRr(response.getRR());
            vo.setType("TXT");
            vo.setValue(response.getValue());
            vo.setParentDomain(readAliyunParentDomainName(response));
            return vo;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(400, "授权验证失败：" + e.getMessage());
        }
    }

    private String readAliyunParentDomainName(GetTxtRecordForVerifyResponseBody response) {
        if (response == null) {
            return null;
        }
        try {
            Method method = response.getClass().getMethod("getParentDomainName");
            Object value = method.invoke(response);
            return value == null ? null : String.valueOf(value);
        } catch (Exception ignored) {
        }
        try {
            Field field = response.getClass().getField("parentDomainName");
            Object value = field.get(response);
            return value == null ? null : String.valueOf(value);
        } catch (Exception ignored) {
            return null;
        }
    }

    private Subdomain assertDomainAvailableForUser(Long domainId, Long userId) {
        Subdomain subdomain = subdomainMapper.selectById(domainId);
        if (subdomain == null || !userId.equals(subdomain.getUserId())) {
            throw new BusinessException(404, "域名不存在");
        }
        if (subdomain.getStatus() != DomainStatusConstants.NORMAL) {
            throw new BusinessException(400, "只能选择状态正常的域名");
        }
        RootDomain rootDomain = rootDomainMapper.selectById(subdomain.getRootDomainId());
        if (rootDomain == null || rootDomain.getStatus() != 0 || rootDomain.getAllowOperation() == null || rootDomain.getAllowOperation() != 1) {
            throw new BusinessException(400, "当前域名所属根域名暂不支持操作");
        }
        assertRootAllowSelfServiceVerification(rootDomain);
        if (rootDomain.getAccountId() == null) {
            throw new BusinessException(400, "当前域名所属根域名未配置 DNS 账号");
        }
        return subdomain;
    }

    /**
     * 根据平台解析最终用于第三方流程的全域名以及对应的父级子域名记录。
     * Vercel 等平台允许在已有子域名下追加最多 {@link #VERCEL_MAX_EXTRA_LABELS} 段子域。
     */
    private ResolvedTarget resolveTarget(String platform, Long domainId, String customDomain, Long userId) {
        if (PLATFORM_VERCEL.equals(platform)) {
            String normalized = normalizeCustomDomain(customDomain);
            Subdomain parent = matchOwnedSubdomain(normalized, userId);
            assertExtraLabelsAllowed(normalized, parent.getFullDomain());
            return new ResolvedTarget(parent, normalized);
        }
        if (domainId == null) {
            throw new BusinessException(400, "域名不能为空");
        }
        Subdomain subdomain = assertDomainAvailableForUser(domainId, userId);
        return new ResolvedTarget(subdomain, subdomain.getFullDomain());
    }

    private String normalizeCustomDomain(String customDomain) {
        if (customDomain == null) {
            throw new BusinessException(400, "请填写要添加的域名");
        }
        String trimmed = customDomain.trim().toLowerCase();
        if (trimmed.isEmpty()) {
            throw new BusinessException(400, "请填写要添加的域名");
        }
        if (trimmed.endsWith(".")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        if (!trimmed.matches("^([a-z0-9]([a-z0-9-]*[a-z0-9])?\\.)+[a-z]{2,}$")) {
            throw new BusinessException(400, "域名格式不正确");
        }
        return trimmed;
    }

    private Subdomain matchOwnedSubdomain(String normalizedDomain, Long userId) {
        List<Subdomain> ownedSubdomains = subdomainMapper.selectList(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getUserId, userId)
                .eq(Subdomain::getStatus, DomainStatusConstants.NORMAL));
        Subdomain best = null;
        int bestLength = -1;
        for (Subdomain item : ownedSubdomains) {
            if (item == null || item.getFullDomain() == null) continue;
            String full = item.getFullDomain().toLowerCase();
            boolean matches = normalizedDomain.equals(full) || normalizedDomain.endsWith("." + full);
            if (matches && full.length() > bestLength) {
                best = item;
                bestLength = full.length();
            }
        }
        if (best == null) {
            throw new BusinessException(400, "该域名不属于当前账号下状态正常的域名");
        }
        RootDomain rootDomain = rootDomainMapper.selectById(best.getRootDomainId());
        if (rootDomain == null || rootDomain.getStatus() != 0 || rootDomain.getAllowOperation() == null || rootDomain.getAllowOperation() != 1) {
            throw new BusinessException(400, "当前域名所属根域名暂不支持操作");
        }
        assertRootAllowSelfServiceVerification(rootDomain);
        if (rootDomain.getAccountId() == null) {
            throw new BusinessException(400, "当前域名所属根域名未配置 DNS 账号");
        }
        return best;
    }

    private void assertExtraLabelsAllowed(String fullDomain, String parentDomain) {
        if (fullDomain.equalsIgnoreCase(parentDomain)) {
            return;
        }
        String prefix = fullDomain.substring(0, fullDomain.length() - parentDomain.length() - 1);
        if (prefix.isEmpty()) {
            throw new BusinessException(400, "域名格式不正确");
        }
        int extraLabels = prefix.split("\\.").length;
        if (extraLabels > VERCEL_MAX_EXTRA_LABELS) {
            throw new BusinessException(400, "域名层级过深，当前最多允许追加 " + VERCEL_MAX_EXTRA_LABELS + " 级子域");
        }
    }

    private record ResolvedTarget(Subdomain parentSubdomain, String fullDomain) {
    }

    private boolean isRootAllowSelfServiceVerification(RootDomain rootDomain) {
        if (rootDomain == null) {
            return false;
        }
        Integer allowed = rootDomain.getAllowSelfServiceVerification();
        return allowed == null || allowed == 1;
    }

    private void assertRootAllowSelfServiceVerification(RootDomain rootDomain) {
        if (!isRootAllowSelfServiceVerification(rootDomain)) {
            throw new BusinessException(403, "当前域名所属根域名未开放自助验证");
        }
    }

    private RootDomain loadRootDomain(FlowState state) {
        Subdomain subdomain = subdomainMapper.selectById(state.getDomainId());
        if (subdomain == null) {
            throw new BusinessException(404, "域名不存在");
        }
        RootDomain rootDomain = rootDomainMapper.selectById(subdomain.getRootDomainId());
        if (rootDomain == null) {
            throw new BusinessException(500, "根域名配置不存在");
        }
        return rootDomain;
    }

    private DnsProviderAccount loadDnsAccount(RootDomain rootDomain) {
        DnsProviderAccount account = dnsProviderAccountMapper.selectById(rootDomain.getAccountId());
        if (account == null) {
            throw new BusinessException(500, "根域名 DNS 账号配置异常");
        }
        return account;
    }

    private void validatePurposeAndPlatform(String purpose, String platform) {
        if (!PURPOSE_SUBDOMAIN_ADD.equals(purpose)) {
            throw new BusinessException(400, "暂不支持该用途");
        }
        if (!PLATFORM_TENCENT.equals(platform)
                && !PLATFORM_ALIYUN.equals(platform)
                && !PLATFORM_VERCEL.equals(platform)) {
            throw new BusinessException(400, "暂不支持该平台");
        }
    }

    private void assertCredentialsPresent(String platform, String accessKey, String secretKey) {
        if (secretKey == null || secretKey.isBlank()) {
            throw new BusinessException(400, "凭证不能为空");
        }
        if (!PLATFORM_VERCEL.equals(platform) && (accessKey == null || accessKey.isBlank())) {
            throw new BusinessException(400, "AccessKey/SecretId 不能为空");
        }
    }

    private void failFlow(FlowState state, String errorMessage) {
        state.setStatus("failed");
        state.setStep(4);
        state.setProgress(100);
        state.setMessage("添加失败，请稍后重试");
        state.setErrorMessage(errorMessage);
        state.setUpdatedAt(now());
        saveState(state);
    }

    private void notifyResult(FlowState state, boolean success) {
        String detail;
        if (success) {
            if (PLATFORM_VERCEL.equals(state.getPlatform())) {
                detail = "请前往 Vercel 项目管理页面手动添加 CNAME / A 记录完成接入。";
            } else {
                detail = "请手动前往平台域名管理页面完成后续 NS 记录接入即可使用。";
            }
        } else {
            detail = state.getErrorMessage() == null ? "请稍后重试。" : state.getErrorMessage();
        }
        notificationService.notifyUserByTemplate(
                state.getUserId(),
                "self_service_verification_result",
                Map.of(
                        "domain", state.getDomain(),
                        "platformName", state.getPlatformName(),
                        "result", success ? "添加成功" : "添加失败",
                        "detail", detail,
                        "finishedAt", now()
                ),
                "self_service_verification_result",
                "self-service-verification:" + state.getFlowId()
        );
    }

    private void sleepWithCancel(FlowState state, int seconds) throws InterruptedException {
        for (int i = 0; i < seconds; i++) {
            Thread.sleep(1000L);
            assertNotCancelled(state);
        }
    }

    private void assertNotCancelled(FlowState state) {
        FlowState latest = loadState(state.getFlowId());
        if (latest != null && Boolean.TRUE.equals(latest.getCancelRequested())) {
            throw new CancelledFlowException();
        }
    }

    private void updateProgress(FlowState state, String status, Integer step, Integer progress, String message) {
        state.setStatus(status);
        state.setStep(step);
        state.setProgress(progress);
        state.setMessage(message);
        state.setUpdatedAt(now());
        saveState(state);
    }

    private void saveState(FlowState state) {
        try {
            stringRedisTemplate.opsForValue().set(FLOW_KEY_PREFIX + state.getFlowId(), objectMapper.writeValueAsString(state), FLOW_TTL);
            stringRedisTemplate.opsForValue().set(USER_FLOW_KEY_PREFIX + state.getUserId(), state.getFlowId(), FLOW_TTL);
        } catch (Exception e) {
            throw new BusinessException(500, "保存流程状态失败");
        }
    }

    private FlowState loadState(String flowId) {
        String json = stringRedisTemplate.opsForValue().get(FLOW_KEY_PREFIX + flowId);
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, FlowState.class);
        } catch (Exception e) {
            return null;
        }
    }

    private void releaseFlow(FlowState state) {
        String userKey = USER_FLOW_KEY_PREFIX + state.getUserId();
        String currentFlowId = stringRedisTemplate.opsForValue().get(userKey);
        if (state.getFlowId().equals(currentFlowId)) {
            stringRedisTemplate.delete(userKey);
            stringRedisTemplate.opsForValue().decrement(RUNNING_COUNT_KEY);
        }
    }

    private boolean isFinished(String status) {
        return "success".equals(status) || "failed".equals(status) || "cancelled".equals(status);
    }

    private String now() {
        return LocalDateTime.now().format(TIME_FORMATTER);
    }

    private static String platformName(String platform) {
        if (PLATFORM_TENCENT.equals(platform)) return "腾讯云DNSPod";
        if (PLATFORM_VERCEL.equals(platform)) return "Vercel";
        return "阿里云DNS云解析";
    }

    private static String manageUrl(String platform) {
        if (PLATFORM_TENCENT.equals(platform)) return "https://console.cloud.tencent.com/dnspod";
        if (PLATFORM_VERCEL.equals(platform)) return "https://vercel.com/dashboard";
        return "https://dns.console.aliyun.com/";
    }

    private SelfServiceVerificationFlowVO toVO(FlowState state) {
        SelfServiceVerificationFlowVO vo = new SelfServiceVerificationFlowVO();
        vo.setFlowId(state.getFlowId());
        vo.setUserId(state.getUserId());
        vo.setDomainId(state.getDomainId());
        vo.setDomain(state.getDomain());
        vo.setPlatform(state.getPlatform());
        vo.setPlatformName(state.getPlatformName());
        vo.setManageUrl(state.getManageUrl());
        vo.setStatus(state.getStatus());
        vo.setStep(state.getStep());
        vo.setProgress(state.getProgress());
        vo.setMessage(state.getMessage());
        vo.setErrorMessage(state.getErrorMessage());
        vo.setCancellable(!isFinished(state.getStatus()));
        vo.setCreatedAt(state.getCreatedAt());
        vo.setUpdatedAt(state.getUpdatedAt());
        vo.setProjectId(state.getProjectId());
        vo.setTxtVerificationTriggered(state.getTxtVerificationTriggered());
        return vo;
    }

    @Data
    public static class FlowState {
        private String flowId;
        private Long userId;
        private Long domainId;
        private String domain;
        private String purpose;
        private String platform;
        private String platformName;
        private String manageUrl;
        private String accessKey;
        private String secretKey;
        private String projectId;
        private String status;
        private Integer step;
        private Integer progress;
        private String message;
        private String errorMessage;
        private Boolean cancelRequested;
        private Boolean txtVerificationTriggered;
        private String txtDomain;
        private String txtRr;
        private String txtType;
        private String txtValue;
        private String rootTxtRecordId;
        private String createdAt;
        private String updatedAt;

        public static FlowState create(Long userId, Subdomain parentSubdomain, String fullDomain, SelfServiceVerificationCreateRequest request) {
            FlowState state = new FlowState();
            String time = LocalDateTime.now().format(TIME_FORMATTER);
            state.setFlowId(UUID.randomUUID().toString().replace("-", ""));
            state.setUserId(userId);
            state.setDomainId(parentSubdomain.getId());
            state.setDomain(fullDomain);
            state.setPurpose(request.getPurpose());
            state.setPlatform(request.getPlatform());
            state.setPlatformName(platformName(request.getPlatform()));
            state.setManageUrl(manageUrl(request.getPlatform()));
            state.setAccessKey(request.getAccessKey());
            state.setSecretKey(request.getSecretKey());
            state.setProjectId(request.getProjectId());
            state.setStatus("pending");
            state.setStep(3);
            state.setProgress(0);
            state.setMessage("流程已创建，等待开始");
            state.setCancelRequested(false);
            state.setCreatedAt(time);
            state.setUpdatedAt(time);
            return state;
        }
    }

    private static class CancelledFlowException extends RuntimeException {
    }
}
