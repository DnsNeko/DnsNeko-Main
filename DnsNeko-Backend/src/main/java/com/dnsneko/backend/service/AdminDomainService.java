package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.constant.DomainStatusConstants;
import com.dnsneko.backend.dto.AdminAddDomainRequest;
import com.dnsneko.backend.dto.AdminSubdomainTransferExecuteRequest;
import com.dnsneko.backend.dto.AdminSubdomainTransferPreviewRequest;
import com.dnsneko.backend.dto.DomainAuditRequest;
import com.dnsneko.backend.dto.DomainStatusRequest;
import com.dnsneko.backend.entity.*;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.*;
import com.dnsneko.backend.vo.AdminSubdomainTransferPreviewVO;
import com.dnsneko.backend.vo.AdminSubdomainVO;
import com.dnsneko.backend.vo.DomainAuditVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 域名审核服务类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminDomainService {

    private final SubdomainMapper subdomainMapper;
    private final DomainAuditMapper domainAuditMapper;
    private final UserMapper userMapper;
    private final UserRestrictionMapper userRestrictionMapper;
    private final MessageMapper messageMapper;
    private final UserMessageMapper userMessageMapper;
    private final RootDomainMapper rootDomainMapper;
    private final DnsRecordMapper dnsRecordMapper;
    private final NotificationService notificationService;
    private final DomainLifecycleService domainLifecycleService;
    private final DomainService domainService;
    private final DnsSyncService dnsSyncService;
    private final DomainAvailabilityCacheService domainAvailabilityCacheService;
    private final WhoisCacheService whoisCacheService;
    private final DomainTransferMapper domainTransferMapper;
    private final DomainTransferItemMapper domainTransferItemMapper;
    private final SystemConfigService systemConfigService;
    private final UserDashboardCacheService userDashboardCacheService;

    /**
     * 获取待审核域名列表
     */
    public IPage<DomainAuditVO> getPendingAudits(Integer page, Integer size, String keyword) {
        Page<Subdomain> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Subdomain> query = new LambdaQueryWrapper<>();
        query.eq(Subdomain::getStatus, 0); // 审核中
        
        // 如果有关键词，先尝试按域名搜索，后续会在内存中过滤用户名
        if (keyword != null && !keyword.isEmpty()) {
            // 先查询用户表，获取匹配用户名的用户ID列表
            LambdaQueryWrapper<User> userQuery = new LambdaQueryWrapper<>();
            userQuery.like(User::getUsername, keyword);
            List<User> matchingUsers = userMapper.selectList(userQuery);
            List<Long> userIds = matchingUsers.stream().map(User::getId).toList();
            
            // 搜索域名或用户ID匹配
            query.and(wrapper -> {
                wrapper.like(Subdomain::getFullDomain, keyword);
                if (!userIds.isEmpty()) {
                    wrapper.or().in(Subdomain::getUserId, userIds);
                }
            });
        }
        
        query.orderByAsc(Subdomain::getRegisterTime);
        
        IPage<Subdomain> result = subdomainMapper.selectPage(pageParam, query);
        
        return result.convert(item -> {
            DomainAuditVO vo = new DomainAuditVO();
            vo.setId(item.getId());
            vo.setUserId(item.getUserId());
            vo.setDomain(item.getFullDomain());
            vo.setApplyReason(item.getApplyReason());
            vo.setRegisterTime(item.getRegisterTime());
            vo.setStatus(item.getStatus());
            
            // 填充用户信息
            User user = userMapper.selectById(item.getUserId());
            if (user != null) {
                vo.setUsername(user.getUsername());
                vo.setEmail(user.getEmail());
            }

            UserRestriction restriction = userRestrictionMapper.selectOne(
                    new LambdaQueryWrapper<UserRestriction>().eq(UserRestriction::getUserId, item.getUserId())
            );
            if (restriction != null) {
                vo.setAdminNote(restriction.getAdminNote());
            }

            RootDomain root = rootDomainMapper.selectById(item.getRootDomainId());
            if (root != null) {
                vo.setRegisterTier(root.getRegisterTier() != null ? root.getRegisterTier() : 0);
            }
            return vo;
        });
    }

    /**
     * 审核域名
     */
    @Transactional(rollbackFor = Exception.class)
    public void auditDomain(Long adminId, Long domainId, DomainAuditRequest request) {
        Subdomain subdomain = subdomainMapper.selectById(domainId);
        if (subdomain == null) {
            throw new BusinessException(404, "域名不存在");
        }
        
        if (subdomain.getStatus() != 0) {
            throw new BusinessException(400, "该域名已审核");
        }
        
        // 更新域名状态
        if (request.getStatus() == 1) { // 通过
            subdomain.setStatus(1); // 已注册
            subdomain.setRegisterTime(LocalDateTime.now());
            subdomainMapper.updateById(subdomain);

            // 记录审核日志
            DomainAudit audit = new DomainAudit();
            audit.setSubdomainId(domainId);
            audit.setStatus(request.getStatus()); // 1-通过
            audit.setAdminId(adminId);
            audit.setRejectReason(request.getRejectReason());
            audit.setAdminNote(request.getAdminNote());
            audit.setAuditTime(LocalDateTime.now());
            domainAuditMapper.insert(audit);

            // 发送站内消息通知用户
            sendMessageToUser(subdomain.getUserId(), subdomain.getFullDomain(), request.getStatus(), request.getRejectReason());

        } else if (request.getStatus() == 2) { // 拒绝
            // 先发送通知
            sendMessageToUser(subdomain.getUserId(), subdomain.getFullDomain(), request.getStatus(), request.getRejectReason());

            // 拒绝直接删除
            subdomainMapper.deleteById(domainId);
            domainAvailabilityCacheService.clearAll();
            
            // 注意：删除子域名会因外键级联删除关联的审核日志，且插入审核日志会因无主键报错，故拒绝状态下不记录审核日志表
        } else {
            throw new BusinessException(400, "无效的审核状态");
        }
    }
    
    private void sendMessageToUser(Long userId, String domain, Integer status, String reason) {
        if (status == 1) {
            notificationService.notifyUserByTemplate(
                    userId,
                    "domain_audit_passed",
                    Map.of(
                            "domain", domain,
                            "reason", reason != null ? reason : "无"
                    ),
                    "domain_audit_result"
            );
        } else {
            notificationService.notifyUserByTemplate(
                    userId,
                    "domain_audit_rejected",
                    Map.of(
                            "domain", domain,
                            "reason", reason != null ? reason : "无"
                    ),
                    "domain_audit_result"
            );
        }
    }

    /**
     * 获取所有子域名列表
     */
    public IPage<AdminSubdomainVO> getSubdomainList(Integer page, Integer size, String keyword, Integer status, Integer remainingDaysMin, Integer remainingDaysMax) {
        Page<Subdomain> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Subdomain> query = new LambdaQueryWrapper<>();
        
        // 关键词搜索：支持搜索域名和用户名
        if (keyword != null && !keyword.isEmpty()) {
            // 先查询用户表，获取匹配用户名的用户ID列表
            LambdaQueryWrapper<User> userQuery = new LambdaQueryWrapper<>();
            userQuery.like(User::getUsername, keyword);
            List<User> matchingUsers = userMapper.selectList(userQuery);
            List<Long> userIds = matchingUsers.stream().map(User::getId).toList();
            
            // 搜索域名或用户ID匹配
            query.and(wrapper -> {
                wrapper.like(Subdomain::getFullDomain, keyword);
                if (!userIds.isEmpty()) {
                    wrapper.or().in(Subdomain::getUserId, userIds);
                }
            });
        }
        
        if (status != null) {
            if (status == DomainStatusConstants.EXPIRED) {
                query.isNotNull(Subdomain::getExpireTime)
                        .le(Subdomain::getExpireTime, LocalDateTime.now());
            } else {
                query.eq(Subdomain::getStatus, status);
            }
        }
        
        // 剩余天数范围过滤：支持最小天数到最大天数的范围
        if (remainingDaysMin != null || remainingDaysMax != null) {
            query.isNotNull(Subdomain::getExpireTime);
            
            if (remainingDaysMin != null) {
                // 最小天数：expireTime >= now + min days
                LocalDateTime minDate = LocalDateTime.now().plusDays(remainingDaysMin);
                query.ge(Subdomain::getExpireTime, minDate);
            }
            
            if (remainingDaysMax != null) {
                // 最大天数：expireTime <= now + max days
                LocalDateTime maxDate = LocalDateTime.now().plusDays(remainingDaysMax);
                query.le(Subdomain::getExpireTime, maxDate);
            }
        }
        
        query.orderByDesc(Subdomain::getId);
        
        IPage<Subdomain> result = subdomainMapper.selectPage(pageParam, query);
        
        return result.convert(item -> {
            AdminSubdomainVO vo = new AdminSubdomainVO();
            vo.setId(item.getId());
            vo.setFullDomain(item.getFullDomain());
            vo.setUserId(item.getUserId());
            vo.setRegisterTime(item.getRegisterTime());
            vo.setStatus(item.getStatus());
            vo.setNotice(item.getNotice());
            vo.setExpireTime(item.getExpireTime());
            boolean expired = domainLifecycleService.isExpired(item);
            vo.setExpired(expired);
            vo.setExpiredNotice(expired ? domainLifecycleService.buildExpiredOperationNotice(item) : null);
            
            User user = userMapper.selectById(item.getUserId());
            if (user != null) {
                vo.setUsername(user.getUsername());
            }
            
            // Get Root Domain Name and permissions
            RootDomain root = rootDomainMapper.selectById(item.getRootDomainId());
            if (root != null) {
                vo.setRootDomain("." + root.getDomain());
                vo.setRootStatus(root.getStatus());
                vo.setRootNotice(root.getNotice());
                vo.setAllowOperation(root.getAllowOperation());
                vo.setAllowRegister(root.getAllowRegister());
                vo.setAllowTransfer(root.getAllowTransfer());
                vo.setRegisterTier(root.getRegisterTier() != null ? root.getRegisterTier() : 0);
            }
            
            // Get DNS record count
            Long recordCount = dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>()
                    .eq(DnsRecord::getSubdomainId, item.getId())
                    .eq(DnsRecord::getDeleted, 0));
            vo.setRecordCount(recordCount.intValue());
            
            return vo;
        });
    }

    /**
     * 更新子域名状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateSubdomainStatus(Long id, DomainStatusRequest request) {
        Subdomain subdomain = subdomainMapper.selectById(id);
        if (subdomain == null) {
            throw new BusinessException(404, "域名不存在");
        }
        
        Integer oldStatus = subdomain.getStatus();
        Integer newStatus = request.getStatus();
        RootDomain rootDomain = null;
        boolean shouldRestoreResolution = false;

        // Check if status changed
        if (!oldStatus.equals(newStatus)) {
            rootDomain = rootDomainMapper.selectById(subdomain.getRootDomainId());
            if (rootDomain == null) {
                 throw new BusinessException(500, "关联根域名不存在");
            }

            // Handle Logic
            // If moving TO Freeze(3) or Ban(4) -> Stop Resolution
            if (newStatus == 3 || newStatus == 4) {
                dnsSyncService.suspendSubdomainResolution(subdomain.getId());
            }
            // If moving FROM Freeze(3) or Ban(4) TO Normal(1) or Forbidden(2) -> Restore Resolution
            else if ((oldStatus == 3 || oldStatus == 4)
                    && (newStatus == 1 || newStatus == 2)
                    && rootDomain.getStatus() == 0
                    && rootDomain.getAllowOperation() != null
                    && rootDomain.getAllowOperation() == 1
                    && !domainLifecycleService.isExpired(subdomain)) {
                shouldRestoreResolution = true;
            }
        }
        
        subdomain.setStatus(newStatus);
        subdomain.setNotice(request.getNotice());
        subdomainMapper.updateById(subdomain);

        if (shouldRestoreResolution) {
            dnsSyncService.restoreSubdomainResolution(subdomain.getId());
        }

        if (!oldStatus.equals(newStatus)) {
            whoisCacheService.evictAll();
        }

        // 发送通知
        String statusText = "未知";
        switch (request.getStatus()) {
            case 1: statusText = "正常"; break;
            case 2: statusText = "禁止操作"; break;
            case 3: statusText = "冻结"; break;
            case 4: statusText = "封禁"; break;
            case 6: statusText = "已注销"; break;
        }
        
        String noticeBlock = request.getNotice() != null && !request.getNotice().isBlank() ? "提示：" + request.getNotice() : "";
        String templateKey;
        String eventKey;
        if (newStatus == DomainStatusConstants.FORBIDDEN || (rootDomainMapper.selectById(subdomain.getRootDomainId()) != null && rootDomainMapper.selectById(subdomain.getRootDomainId()).getAllowOperation() == 0)) {
            templateKey = "domain_forbidden_notice";
            eventKey = "domain_forbidden_notice";
        } else if (newStatus == DomainStatusConstants.FROZEN || newStatus == DomainStatusConstants.BANNED) {
            templateKey = "domain_status_abnormal";
            eventKey = "domain_status_abnormal";
        } else {
            templateKey = "domain_status_restore";
            eventKey = "domain_status_restore";
        }
        notificationService.notifyUserByTemplate(
                subdomain.getUserId(),
                templateKey,
                Map.of(
                        "domain", subdomain.getFullDomain(),
                        "statusText", statusText,
                        "noticeBlock", noticeBlock
                ),
                eventKey
        );
    }

    /**
     * 后台续期子域名
     */
    @Transactional(rollbackFor = Exception.class)
    public void renewSubdomain(Long id, Integer years) {
        Subdomain subdomain = subdomainMapper.selectById(id);
        if (subdomain == null) {
            throw new BusinessException(404, "域名不存在");
        }
        domainService.renewDomainByAdmin(id, years);
    }

    /**
     * 获取子域名详情
     */
    public AdminSubdomainVO getSubdomainDetail(Long id) {
        Subdomain subdomain = subdomainMapper.selectById(id);
        if (subdomain == null) {
            throw new BusinessException(404, "域名不存在");
        }

        AdminSubdomainVO vo = new AdminSubdomainVO();
        vo.setId(subdomain.getId());
        vo.setFullDomain(subdomain.getFullDomain());
        vo.setUserId(subdomain.getUserId());
        vo.setRegisterTime(subdomain.getRegisterTime());
        vo.setStatus(subdomain.getStatus());
        vo.setNotice(subdomain.getNotice());
        vo.setExpireTime(subdomain.getExpireTime());
        boolean expired = domainLifecycleService.isExpired(subdomain);
        vo.setExpired(expired);
        vo.setExpiredNotice(expired ? domainLifecycleService.buildExpiredOperationNotice(subdomain) : null);

        User user = userMapper.selectById(subdomain.getUserId());
        if (user != null) {
            vo.setUsername(user.getUsername());
            vo.setEmail(user.getEmail());
        }

        RootDomain root = rootDomainMapper.selectById(subdomain.getRootDomainId());
        if (root != null) {
            vo.setRootDomain("." + root.getDomain());
            vo.setRootStatus(root.getStatus());
            vo.setRootNotice(root.getNotice());
            vo.setAllowOperation(root.getAllowOperation());
            vo.setAllowRegister(root.getAllowRegister());
            vo.setAllowTransfer(root.getAllowTransfer());
            vo.setDnsProvider(root.getDnsProvider());
            vo.setProviderPlanCode(root.getProviderPlanCode());
            vo.setProviderPlanName(root.getProviderPlanName());
            vo.setProviderMinTtl(root.getProviderMinTtl());
            vo.setProviderMaxTtl(root.getProviderMaxTtl());
            vo.setProviderMaxLoadBalance(root.getProviderMaxLoadBalance());
            vo.setProviderMaxSubdomainLevel(root.getProviderMaxSubdomainLevel());
            vo.setProviderDefaultTtl(root.getProviderDefaultTtl());
            vo.setProviderCapabilitySnapshot(root.getProviderCapabilitySnapshot());
            vo.setRegisterTier(root.getRegisterTier() != null ? root.getRegisterTier() : 0);
        }

        return vo;
    }

    /**
     * 后台手动检查域名是否被注册
     */
    public boolean checkDomainRegistered(Long rootDomainId, String prefix) {
        RootDomain rootDomain = rootDomainMapper.selectById(rootDomainId);
        if (rootDomain == null) {
            throw new BusinessException(400, "根域名不存在");
        }
        String fullDomain = prefix + "." + rootDomain.getDomain();
        LambdaQueryWrapper<Subdomain> query = new LambdaQueryWrapper<>();
        query.eq(Subdomain::getFullDomain, fullDomain);
        return subdomainMapper.selectCount(query) > 0;
    }

    /**
     * 后台手动添加域名
     */
    @Transactional(rollbackFor = Exception.class)
    public void addDomain(AdminAddDomainRequest request) {
        RootDomain rootDomain = rootDomainMapper.selectById(request.getRootDomainId());
        if (rootDomain == null) {
            throw new BusinessException(400, "根域名不存在");
        }

        LambdaQueryWrapper<User> userQuery = new LambdaQueryWrapper<>();
        userQuery.eq(User::getUid, request.getUid());
        User user = userMapper.selectOne(userQuery);
        if (user == null) {
            throw new BusinessException(400, "未找到该 UID 对应的用户");
        }

        String fullDomain = request.getPrefix() + "." + rootDomain.getDomain();

        // 检查域名是否已存在
        if (checkDomainRegistered(request.getRootDomainId(), request.getPrefix())) {
            throw new BusinessException(400, "该域名已被注册");
        }

        LocalDateTime applyTime = LocalDateTime.now();

        // 创建子域名记录
        Subdomain subdomain = new Subdomain();
        subdomain.setUserId(user.getId());
        subdomain.setRootDomainId(rootDomain.getId());
        subdomain.setSubdomain(request.getPrefix());
        subdomain.setFullDomain(fullDomain);
        subdomain.setStatus(1); // 直接设定为已注册(正常)
        subdomain.setApplyReason("管理员后台手动添加");
        subdomain.setRegisterTime(applyTime);
        subdomain.setExpireTime(applyTime.plusYears(request.getDurationYears()));

        try {
            subdomainMapper.insert(subdomain);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(400, "该域名已被注册");
        }
        
        domainAvailabilityCacheService.clearAll();
    }

    /**
     * 后台预览子域名转移
     */
    public AdminSubdomainTransferPreviewVO previewSubdomainTransfer(AdminSubdomainTransferPreviewRequest request) {
        Subdomain subdomain = getExistingSubdomain(request.getSubdomainId());
        User fromUser = getExistingUser(subdomain.getUserId());
        User targetUser = findUserByUid(request.getTargetUid());
        validateSubdomainTransfer(subdomain, fromUser, targetUser);
        return buildSubdomainTransferPreview(subdomain, fromUser, targetUser);
    }

    /**
     * 后台执行子域名转移
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeSubdomainTransfer(AdminSubdomainTransferExecuteRequest request) {
        Subdomain subdomain = getExistingSubdomain(request.getSubdomainId());
        User fromUser = getExistingUser(subdomain.getUserId());
        User targetUser = findUserByUid(request.getTargetUid());
        validateSubdomainTransfer(subdomain, fromUser, targetUser);

        cancelPendingTransfersForSubdomain(subdomain.getId());

        subdomain.setUserId(targetUser.getId());
        subdomainMapper.updateById(subdomain);

        if (!Boolean.FALSE.equals(request.getNotifyUsers())) {
            Map<String, Object> variables = Map.of(
                    "domains", subdomain.getFullDomain(),
                    "fromUsername", fromUser.getUsername(),
                    "toUsername", targetUser.getUsername()
            );
            notificationService.notifyUserByTemplate(fromUser.getId(), "domain_transfer_accepted", variables, "domain_transfer_result");
            notificationService.notifyUserByTemplate(targetUser.getId(), "domain_transfer_accepted", variables, "domain_transfer_result");
        }
        userDashboardCacheService.evictUserDashboards(fromUser.getId(), targetUser.getId());
    }

    private Subdomain getExistingSubdomain(Long subdomainId) {
        Subdomain subdomain = subdomainMapper.selectById(subdomainId);
        if (subdomain == null) {
            throw new BusinessException(404, "域名不存在");
        }
        return subdomain;
    }

    private User getExistingUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
    }

    private User findUserByUid(String uid) {
        if (!StringUtils.hasText(uid)) {
            throw new BusinessException(400, "目标用户UID不能为空");
        }
        User targetUser = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUid, uid.trim()));
        if (targetUser == null) {
            throw new BusinessException(404, "未找到该 UID 对应的用户");
        }
        return targetUser;
    }

    private void validateSubdomainTransfer(Subdomain subdomain, User fromUser, User targetUser) {
        if (Objects.equals(subdomain.getStatus(), 0)) {
            throw new BusinessException(400, "审核中的域名无法转移");
        }
        if (Objects.equals(fromUser.getId(), targetUser.getId())) {
            throw new BusinessException(400, "不能转移给当前所属账号");
        }
        if (targetUser.getStatus() != null && targetUser.getStatus() != 0) {
            throw new BusinessException(400, "目标账号状态异常，无法接收域名");
        }

        int maxDomains = targetUser.getDomainLimit() != null
                ? targetUser.getDomainLimit()
                : systemConfigService.getIntConfigValue("max_domains_per_user", 50);
        long currentDomainCount = subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getUserId, targetUser.getId())
                .in(Subdomain::getStatus, 0, 1, 2));
        if (currentDomainCount + 1 > maxDomains) {
            throw new BusinessException(400, "接收失败：目标账号域名数量将达到上限（每账号最多 " + maxDomains + " 个域名）");
        }
    }

    private AdminSubdomainTransferPreviewVO buildSubdomainTransferPreview(Subdomain subdomain, User fromUser, User targetUser) {
        AdminSubdomainTransferPreviewVO vo = new AdminSubdomainTransferPreviewVO();
        vo.setSubdomainId(subdomain.getId());
        vo.setFullDomain(subdomain.getFullDomain());
        vo.setStatus(subdomain.getStatus());
        vo.setRegisterTime(subdomain.getRegisterTime());
        vo.setExpireTime(subdomain.getExpireTime());
        Long recordCount = dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, subdomain.getId())
                .eq(DnsRecord::getDeleted, 0));
        vo.setRecordCount(recordCount.intValue());
        vo.setFromUserId(fromUser.getId());
        vo.setFromUid(fromUser.getUid());
        vo.setFromUsername(fromUser.getUsername());
        vo.setToUserId(targetUser.getId());
        vo.setToUid(targetUser.getUid());
        vo.setToUsername(targetUser.getUsername());
        return vo;
    }

    private void cancelPendingTransfersForSubdomain(Long subdomainId) {
        List<DomainTransferItem> items = domainTransferItemMapper.selectList(new LambdaQueryWrapper<DomainTransferItem>()
                .eq(DomainTransferItem::getSubdomainId, subdomainId));
        if (items.isEmpty()) {
            return;
        }
        List<Long> transferIds = items.stream()
                .map(DomainTransferItem::getTransferId)
                .distinct()
                .toList();
        List<DomainTransfer> pendingTransfers = domainTransferMapper.selectList(new LambdaQueryWrapper<DomainTransfer>()
                .in(DomainTransfer::getId, transferIds)
                .eq(DomainTransfer::getStatus, 0));
        for (DomainTransfer transfer : pendingTransfers) {
            transfer.setStatus(3);
            transfer.setCancelledAt(LocalDateTime.now());
            transfer.setHandledAt(LocalDateTime.now());
            transfer.setHandleReason("管理员后台转移，系统自动撤销");
            domainTransferMapper.updateById(transfer);
        }
    }
}
