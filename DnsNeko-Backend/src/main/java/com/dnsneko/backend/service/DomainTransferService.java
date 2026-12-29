package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.dto.DomainTransferActionRequest;
import com.dnsneko.backend.dto.DomainTransferCreateRequest;
import com.dnsneko.backend.entity.DomainTransfer;
import com.dnsneko.backend.entity.DomainTransferItem;
import com.dnsneko.backend.entity.DnsRecord;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.entity.UserRestriction;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.DnsRecordMapper;
import com.dnsneko.backend.mapper.DomainTransferItemMapper;
import com.dnsneko.backend.mapper.DomainTransferMapper;
import com.dnsneko.backend.mapper.RootDomainMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.mapper.UserRestrictionMapper;
import com.dnsneko.backend.vo.DomainTransferListVO;
import com.dnsneko.backend.vo.DomainTransferTargetVO;
import com.dnsneko.backend.vo.DomainTransferVO;
import com.dnsneko.backend.vo.DomainTransferDomainVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DomainTransferService {

    private static final int STATUS_PENDING = 0;
    private static final int STATUS_ACCEPTED = 1;
    private static final int STATUS_REJECTED = 2;
    private static final int STATUS_CANCELLED = 3;
    private static final int STATUS_TIMEOUT = 4;

    private final DnsRecordMapper dnsRecordMapper;
    private final DomainTransferMapper domainTransferMapper;
    private final DomainTransferItemMapper domainTransferItemMapper;
    private final SubdomainMapper subdomainMapper;
    private final RootDomainMapper rootDomainMapper;
    private final UserMapper userMapper;
    private final UserRestrictionMapper userRestrictionMapper;
    private final LoginVerificationService loginVerificationService;
    private final NotificationService notificationService;
    private final SystemConfigService systemConfigService;
    private final UserRestrictionService userRestrictionService;
    private final UserDashboardCacheService userDashboardCacheService;

    public static final class TimeoutTransferProcessStats {
        private final int candidateCount;
        private final int timeoutCount;

        public TimeoutTransferProcessStats(int candidateCount, int timeoutCount) {
            this.candidateCount = candidateCount;
            this.timeoutCount = timeoutCount;
        }

        public int getCandidateCount() {
            return candidateCount;
        }

        public int getTimeoutCount() {
            return timeoutCount;
        }
    }

    public List<Map<String, Object>> getTransferableDomains(Long userId) {
        List<Subdomain> domains = subdomainMapper.selectList(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getUserId, userId)
                .in(Subdomain::getStatus, 1, 2, 3, 4)
                .orderByAsc(Subdomain::getFullDomain));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Subdomain domain : domains) {
            RootDomain rootDomain = rootDomainMapper.selectById(domain.getRootDomainId());
            String disabledReason = null;
            if (domain.getStatus() != null && domain.getStatus() != 1) {
                disabledReason = "域名：" + domain.getFullDomain() + "，暂时无法转移，若有疑问请提交工单";
            } else if (rootDomain == null || (rootDomain.getAllowTransfer() != null && rootDomain.getAllowTransfer() != 1)) {
                disabledReason = "域名：" + domain.getFullDomain() + "，所属根域名下所有子域名暂时无法转移，若有疑问请提交工单";
            } else if (hasPendingTransferForDomain(domain.getId())) {
                disabledReason = "该域名已有待处理转移申请";
            } else if (hasTodayBlockedTransfer(domain.getId())) {
                disabledReason = "该域名今日已提交过转移申请，暂不可再次发起";
            }
            Map<String, Object> item = new HashMap<>();
            item.put("id", domain.getId());
            item.put("domain", domain.getFullDomain());
            item.put("status", domain.getStatus());
            item.put("disabled", disabledReason != null);
            item.put("disabledReason", disabledReason);
            result.add(item);
        }
        return result;
    }

    public DomainTransferTargetVO findTargetUser(String keyword, Long currentUserId) {
        User target = findExistingTargetUser(keyword);
        if (target.getId().equals(currentUserId)) {
            throw new BusinessException(400, "不能转移给当前账号");
        }
        if (target.getStatus() != null && target.getStatus() != 0) {
            throw new BusinessException(400, "目标账号状态异常，无法接收域名");
        }
        UserRestriction restriction = getUserRestriction(target.getId());
        if (restriction != null && restriction.getRestrictTransferDomain() != null && restriction.getRestrictTransferDomain() == 1) {
            throw new BusinessException(400, "目标账号当前禁止接收域名转移");
        }
        return buildTargetVO(target);
    }

    public void sendTransferVerifyCode(Long userId, String clientIp) {
        User user = getExistingUser(userId);
        loginVerificationService.sendCode(
                user,
                clientIp,
                "域名转移验证码",
                "您正在进行域名转移操作，本次验证码为 <strong>%s</strong>，10分钟内有效。若非本人操作，请忽略此邮件。",
                "mail.domain_transfer_unavailable"
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public Long createTransfer(Long userId, DomainTransferCreateRequest request) {
        User fromUser = getExistingUser(userId);
        ensureUserCanTransfer(userId);
        loginVerificationService.verifyCode(fromUser.getEmail(), request.getEmailCode().trim());

        DomainTransferTargetVO targetVO = findTargetUser(request.getTargetKeyword(), userId);
        List<Subdomain> selectedDomains = loadAndValidateDomains(userId, request.getDomainIds());

        DomainTransfer transfer = new DomainTransfer();
        transfer.setFromUserId(userId);
        transfer.setToUserId(targetVO.getUserId());
        transfer.setTargetKeyword(request.getTargetKeyword().trim());
        transfer.setStatus(STATUS_PENDING);
        transfer.setDomainCount(selectedDomains.size());
        transfer.setTransferToken(UUID.randomUUID().toString().replace("-", ""));
        transfer.setExpireAt(LocalDateTime.now().plusDays(getTransferTimeoutDays()));
        domainTransferMapper.insert(transfer);

        for (Subdomain domain : selectedDomains) {
            DomainTransferItem item = new DomainTransferItem();
            item.setTransferId(transfer.getId());
            item.setSubdomainId(domain.getId());
            item.setFullDomain(domain.getFullDomain());
            domainTransferItemMapper.insert(item);
        }

        List<String> domains = selectedDomains.stream().map(Subdomain::getFullDomain).toList();
        Map<String, Object> senderVars = Map.of(
                "domains", String.join("、", domains),
                "targetUsername", targetVO.getUsername()
        );
        Map<String, Object> receiverVars = Map.of(
                "domains", String.join("、", domains),
                "fromUsername", fromUser.getUsername()
        );
        notificationService.notifyUserByTemplate(userId, "domain_transfer_applied_sender", senderVars, "domain_transfer_notice");
        notificationService.notifyUserByTemplate(targetVO.getUserId(), "domain_transfer_applied_receiver", receiverVars, "domain_transfer_notice");

        loginVerificationService.consumeCode(fromUser.getEmail());
        return transfer.getId();
    }

    public IPage<DomainTransferListVO> getTransferOutList(Long userId, Integer page, Integer size, Integer status) {
        return buildTransferPage(userId, true, page, size, status);
    }

    public IPage<DomainTransferListVO> getTransferInList(Long userId, Integer page, Integer size, Integer status) {
        return buildTransferPage(userId, false, page, size, status);
    }

    public DomainTransferVO getTransferDetail(Long userId, Long id, boolean outgoing) {
        DomainTransfer transfer = getTransferForUser(id, userId, outgoing);
        return buildTransferDetailVO(transfer, userId, outgoing);
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancelTransfer(Long userId, Long id, String reason) {
        DomainTransfer transfer = getTransferForUser(id, userId, true);
        if (!Objects.equals(transfer.getStatus(), STATUS_PENDING)) {
            throw new BusinessException(400, "当前状态不可撤销");
        }
        transfer.setStatus(STATUS_CANCELLED);
        transfer.setCancelledAt(LocalDateTime.now());
        transfer.setHandledAt(LocalDateTime.now());
        transfer.setHandleReason(StringUtils.hasText(reason) ? reason.trim() : "转出方已撤销");
        domainTransferMapper.updateById(transfer);
        notifyTransferResult(transfer, "domain_transfer_cancelled", "domain_transfer_result", transfer.getHandleReason());
        userDashboardCacheService.evictUserDashboards(transfer.getFromUserId(), transfer.getToUserId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void rejectTransfer(Long userId, Long id, String reason) {
        DomainTransfer transfer = getTransferForUser(id, userId, false);
        if (!Objects.equals(transfer.getStatus(), STATUS_PENDING)) {
            throw new BusinessException(400, "当前状态不可拒绝");
        }
        transfer.setStatus(STATUS_REJECTED);
        transfer.setHandledAt(LocalDateTime.now());
        transfer.setHandleReason(StringUtils.hasText(reason) ? reason.trim() : "接收方已拒绝");
        domainTransferMapper.updateById(transfer);
        notifyTransferResult(transfer, "domain_transfer_rejected", "domain_transfer_result", transfer.getHandleReason());
        userDashboardCacheService.evictUserDashboards(transfer.getFromUserId(), transfer.getToUserId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void acceptTransfer(Long userId, Long id) {
        DomainTransfer transfer = getTransferForUser(id, userId, false);
        if (!Objects.equals(transfer.getStatus(), STATUS_PENDING)) {
            throw new BusinessException(400, "当前状态不可接受");
        }
        User toUser = getExistingUser(userId);
        ensureReceiverCanTransfer(toUser.getId());
        List<DomainTransferItem> items = getTransferItems(transfer.getId());
        if (items.isEmpty()) {
            throw new BusinessException(400, "转移域名明细不存在");
        }
        ensureReceiverWithinDomainLimit(userId, items.size());
        for (DomainTransferItem item : items) {
            Subdomain subdomain = subdomainMapper.selectById(item.getSubdomainId());
            if (subdomain == null || !subdomain.getUserId().equals(transfer.getFromUserId())) {
                throw new BusinessException(400, "域名所有权已发生变更，转移失败");
            }
            subdomain.setUserId(userId);
            subdomainMapper.updateById(subdomain);
        }
        transfer.setStatus(STATUS_ACCEPTED);
        transfer.setHandledAt(LocalDateTime.now());
        transfer.setHandleReason("接收方已接受");
        domainTransferMapper.updateById(transfer);
        notifyTransferResult(transfer, "domain_transfer_accepted", "domain_transfer_result", transfer.getHandleReason());
        userDashboardCacheService.evictUserDashboards(transfer.getFromUserId(), transfer.getToUserId());
    }

    @Transactional(rollbackFor = Exception.class)
    public TimeoutTransferProcessStats processTimeoutTransfers() {
        List<DomainTransfer> transfers = domainTransferMapper.selectList(new LambdaQueryWrapper<DomainTransfer>()
                .eq(DomainTransfer::getStatus, STATUS_PENDING)
                .le(DomainTransfer::getExpireAt, LocalDateTime.now()));
        int timeoutCount = 0;
        for (DomainTransfer transfer : transfers) {
            transfer.setStatus(STATUS_TIMEOUT);
            transfer.setHandledAt(LocalDateTime.now());
            transfer.setHandleReason("超时未处理，系统自动拒绝");
            domainTransferMapper.updateById(transfer);
            notifyTransferResult(transfer, "domain_transfer_timeout", "domain_transfer_result", transfer.getHandleReason());
            userDashboardCacheService.evictUserDashboards(transfer.getFromUserId(), transfer.getToUserId());
            timeoutCount++;
        }
        TimeoutTransferProcessStats stats = new TimeoutTransferProcessStats(transfers.size(), timeoutCount);
        if (stats.getCandidateCount() > 0) {
            log.info("[域名转移] 超时转移服务处理完成: candidateCount={}, timeoutCount={}",
                    stats.getCandidateCount(), stats.getTimeoutCount());
        }
        return stats;
    }

    private void notifyTransferResult(DomainTransfer transfer, String templateKey, String mailPushKey, String reason) {
        List<String> domains = getTransferItems(transfer.getId()).stream().map(DomainTransferItem::getFullDomain).toList();
        User fromUser = userMapper.selectById(transfer.getFromUserId());
        User toUser = userMapper.selectById(transfer.getToUserId());
        Map<String, Object> variables = new HashMap<>();
        variables.put("domains", String.join("、", domains));
        variables.put("fromUsername", fromUser != null ? fromUser.getUsername() : "用户");
        variables.put("toUsername", toUser != null ? toUser.getUsername() : "用户");
        variables.put("reason", reason);
        notificationService.notifyUserByTemplate(transfer.getFromUserId(), templateKey, variables, mailPushKey);
        notificationService.notifyUserByTemplate(transfer.getToUserId(), templateKey, variables, mailPushKey);
    }

    private IPage<DomainTransferListVO> buildTransferPage(Long userId, boolean outgoing, Integer page, Integer size, Integer status) {
        Page<DomainTransfer> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<DomainTransfer> query = new LambdaQueryWrapper<>();
        query.eq(outgoing ? DomainTransfer::getFromUserId : DomainTransfer::getToUserId, userId);
        if (status != null) {
            query.eq(DomainTransfer::getStatus, status);
        }
        query.orderByDesc(DomainTransfer::getId);
        IPage<DomainTransfer> result = domainTransferMapper.selectPage(pageParam, query);
        return result.convert(item -> buildListVO(item, userId, outgoing));
    }

    private DomainTransferListVO buildListVO(DomainTransfer transfer, Long userId, boolean outgoing) {
        DomainTransferListVO vo = new DomainTransferListVO();
        vo.setId(transfer.getId());
        vo.setStatus(transfer.getStatus());
        vo.setStatusText(getStatusText(transfer.getStatus()));
        vo.setDomainCount(transfer.getDomainCount());
        vo.setDomains(getTransferItems(transfer.getId()).stream().map(DomainTransferItem::getFullDomain).toList());
        User counterpart = userMapper.selectById(outgoing ? transfer.getToUserId() : transfer.getFromUserId());
        if (counterpart != null) {
            vo.setCounterpartUsername(counterpart.getUsername());
            vo.setCounterpartAvatar(counterpart.getAvatar());
            vo.setCounterpartMaskedEmail(maskEmail(counterpart.getEmail()));
        }
        vo.setCreateTime(transfer.getCreatedAt());
        vo.setExpireAt(transfer.getExpireAt());
        vo.setHandledAt(transfer.getHandledAt());
        return vo;
    }

    private DomainTransferVO buildTransferDetailVO(DomainTransfer transfer, Long userId, boolean outgoing) {
        DomainTransferVO vo = new DomainTransferVO();
        vo.setId(transfer.getId());
        vo.setStatus(transfer.getStatus());
        vo.setStatusText(getStatusText(transfer.getStatus()));
        vo.setDomainCount(transfer.getDomainCount());
        vo.setTargetKeyword(transfer.getTargetKeyword());
        vo.setHandleReason(transfer.getHandleReason());
        vo.setCreateTime(transfer.getCreatedAt());
        vo.setExpireAt(transfer.getExpireAt());
        vo.setHandledAt(transfer.getHandledAt());
        vo.setCancelledAt(transfer.getCancelledAt());
        List<DomainTransferItem> transferItems = getTransferItems(transfer.getId());
        vo.setDomains(transferItems.stream().map(DomainTransferItem::getFullDomain).toList());
        vo.setDomainDetails(transferItems.stream().map(item -> {
            DomainTransferDomainVO domainVO = new DomainTransferDomainVO();
            domainVO.setId(item.getSubdomainId());
            domainVO.setDomain(item.getFullDomain());
            Subdomain subdomain = subdomainMapper.selectById(item.getSubdomainId());
            if (subdomain != null) {
                domainVO.setRegisterTime(subdomain.getRegisterTime());
                domainVO.setExpireTime(subdomain.getExpireTime());
                Long recordCount = dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>()
                        .eq(DnsRecord::getSubdomainId, subdomain.getId())
                        .eq(DnsRecord::getDeleted, 0));
                domainVO.setRecordCount(recordCount.intValue());
            }
            return domainVO;
        }).toList());
        User fromUser = userMapper.selectById(transfer.getFromUserId());
        User toUser = userMapper.selectById(transfer.getToUserId());
        if (fromUser != null) {
            vo.setFromUserId(fromUser.getId());
            vo.setFromUsername(fromUser.getUsername());
            vo.setFromAvatar(fromUser.getAvatar());
        }
        if (toUser != null) {
            vo.setToUserId(toUser.getId());
            vo.setToUsername(toUser.getUsername());
            vo.setToAvatar(toUser.getAvatar());
            vo.setToMaskedEmail(maskEmail(toUser.getEmail()));
        }
        vo.setRemainingDays(transfer.getExpireAt() == null ? 0 : Math.max(0, (int) Duration.between(LocalDateTime.now(), transfer.getExpireAt()).toDays()));
        vo.setCanCancel(outgoing && Objects.equals(transfer.getStatus(), STATUS_PENDING));
        vo.setCanAccept(!outgoing && Objects.equals(transfer.getStatus(), STATUS_PENDING));
        vo.setCanReject(!outgoing && Objects.equals(transfer.getStatus(), STATUS_PENDING));
        return vo;
    }

    private DomainTransfer getTransferForUser(Long id, Long userId, boolean outgoing) {
        DomainTransfer transfer = domainTransferMapper.selectById(id);
        if (transfer == null) {
            throw new BusinessException(404, "转移申请不存在");
        }
        Long expectedUserId = outgoing ? transfer.getFromUserId() : transfer.getToUserId();
        if (!Objects.equals(expectedUserId, userId)) {
            throw new BusinessException(403, "无权访问该转移申请");
        }
        return transfer;
    }

    private List<Subdomain> loadAndValidateDomains(Long userId, List<Long> domainIds) {
        Set<Long> uniqueIds = new LinkedHashSet<>(domainIds);
        List<Subdomain> selectedDomains = new ArrayList<>();
        for (Long domainId : uniqueIds) {
            Subdomain domain = subdomainMapper.selectById(domainId);
            if (domain == null || !Objects.equals(domain.getUserId(), userId)) {
                throw new BusinessException(400, "存在无权转移的域名");
            }
            if (hasPendingTransferForDomain(domainId)) {
                throw new BusinessException(400, "域名 " + domain.getFullDomain() + " 已有待处理转移申请，请先处理该申请");
            }
            if (hasTodayBlockedTransfer(domainId)) {
                throw new BusinessException(400, "域名 " + domain.getFullDomain() + " 今日不可再次提交转移申请");
            }
            if (domain.getStatus() == null || domain.getStatus() != 1) {
                throw new BusinessException(400, "域名：" + domain.getFullDomain() + "，暂时无法转移，若有疑问请提交工单");
            }
            RootDomain rootDomain = rootDomainMapper.selectById(domain.getRootDomainId());
            if (rootDomain == null || rootDomain.getAllowTransfer() == null || rootDomain.getAllowTransfer() != 1) {
                throw new BusinessException(400, "域名：" + domain.getFullDomain() + "，所属根域名下所有子域名暂时无法转移，若有疑问请提交工单");
            }
            selectedDomains.add(domain);
        }
        if (selectedDomains.isEmpty()) {
            throw new BusinessException(400, "请选择要转移的域名");
        }
        return selectedDomains;
    }

    private boolean hasPendingTransferForDomain(Long domainId) {
        List<DomainTransferItem> items = domainTransferItemMapper.selectList(new LambdaQueryWrapper<DomainTransferItem>()
                .eq(DomainTransferItem::getSubdomainId, domainId));
        if (items.isEmpty()) {
            return false;
        }
        List<Long> transferIds = items.stream().map(DomainTransferItem::getTransferId).distinct().toList();
        return domainTransferMapper.selectCount(new LambdaQueryWrapper<DomainTransfer>()
                .in(DomainTransfer::getId, transferIds)
                .eq(DomainTransfer::getStatus, STATUS_PENDING)) > 0;
    }

    private boolean hasTodayBlockedTransfer(Long domainId) {
        List<DomainTransferItem> items = domainTransferItemMapper.selectList(new LambdaQueryWrapper<DomainTransferItem>()
                .eq(DomainTransferItem::getSubdomainId, domainId)
                .ge(DomainTransferItem::getCreatedAt, LocalDate.now().atStartOfDay()));
        if (items.isEmpty()) {
            return false;
        }
        List<Long> transferIds = items.stream().map(DomainTransferItem::getTransferId).distinct().toList();
        return domainTransferMapper.selectCount(new LambdaQueryWrapper<DomainTransfer>()
                .in(DomainTransfer::getId, transferIds)
                .in(DomainTransfer::getStatus, STATUS_CANCELLED, STATUS_REJECTED, STATUS_TIMEOUT)) > 0;
    }

    private List<DomainTransferItem> getTransferItems(Long transferId) {
        return domainTransferItemMapper.selectList(new LambdaQueryWrapper<DomainTransferItem>()
                .eq(DomainTransferItem::getTransferId, transferId)
                .orderByAsc(DomainTransferItem::getId));
    }

    private void ensureUserCanTransfer(Long userId) {
        userRestrictionService.assertCanTransfer(userId);
    }

    private void ensureReceiverCanTransfer(Long userId) {
        UserRestriction restriction = getUserRestriction(userId);
        if (restriction != null && restriction.getRestrictTransferDomain() != null && restriction.getRestrictTransferDomain() == 1) {
            throw new BusinessException(403, "当前账号已被禁止接收域名转移");
        }
    }

    private void ensureReceiverWithinDomainLimit(Long userId, int incomingCount) {
        User user = getExistingUser(userId);
        int maxDomains = user.getDomainLimit() != null ? user.getDomainLimit() : systemConfigService.getIntConfigValue("max_domains_per_user", 50);
        long currentDomainCount = subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getUserId, userId)
                .in(Subdomain::getStatus, 0, 1, 2));
        long totalAfterAccept = currentDomainCount + incomingCount;
        if (totalAfterAccept > maxDomains) {
            throw new BusinessException(400, "接收失败：您的域名数量将在接受后达到 " + totalAfterAccept + " 个，已达到上限（每账号最多 " + maxDomains + " 个域名）");
        }
    }

    private UserRestriction getUserRestriction(Long userId) {
        return userRestrictionMapper.selectOne(new LambdaQueryWrapper<UserRestriction>()
                .eq(UserRestriction::getUserId, userId));
    }

    private User findExistingTargetUser(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            throw new BusinessException(400, "目标用户名/邮箱不能为空");
        }
        String value = keyword.trim();
        User target = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, value)
                .or()
                .eq(User::getEmail, value)
                .last("limit 1"));
        if (target == null) {
            throw new BusinessException(404, "目标用户不存在，请检查目标用户名/邮箱");
        }
        return target;
    }

    private DomainTransferTargetVO buildTargetVO(User user) {
        DomainTransferTargetVO vo = new DomainTransferTargetVO();
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setEmail(user.getEmail());
        vo.setMaskedEmail(maskEmail(user.getEmail()));
        vo.setAvatar(user.getAvatar());
        return vo;
    }

    private User getExistingUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
    }

    private int getTransferTimeoutDays() {
        return Math.max(1, systemConfigService.getIntConfigValue("domain_transfer_timeout_days", 3));
    }

    private String maskEmail(String email) {
        if (!StringUtils.hasText(email) || !email.contains("@")) {
            return "";
        }
        String[] parts = email.split("@", 2);
        String local = parts[0];
        if (local.length() <= 2) {
            return local.charAt(0) + "***@" + parts[1];
        }
        return local.substring(0, 1) + "***" + local.substring(local.length() - 1) + "@" + parts[1];
    }

    private String getStatusText(Integer status) {
        if (Objects.equals(status, STATUS_PENDING)) return "待接受";
        if (Objects.equals(status, STATUS_ACCEPTED)) return "已转移";
        if (Objects.equals(status, STATUS_REJECTED)) return "已拒绝";
        if (Objects.equals(status, STATUS_CANCELLED)) return "已撤销";
        if (Objects.equals(status, STATUS_TIMEOUT)) return "超时拒绝";
        return "未知";
    }
}
