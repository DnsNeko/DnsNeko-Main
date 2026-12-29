package com.dnsneko.backend.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.dto.UserRestrictionRequest;
import com.dnsneko.backend.dto.UserStatusRequest;
import com.dnsneko.backend.entity.*;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.*;
import com.dnsneko.backend.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/**
 * 后台用户管理服务
 */
@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserMapper userMapper;
    private final UserRestrictionMapper userRestrictionMapper;
    private final UserProfileMapper userProfileMapper;
    private final SubdomainMapper subdomainMapper;
    private final DnsRecordMapper dnsRecordMapper;
    private final TicketMapper ticketMapper;
    private final NotificationService notificationService;
    private final SystemConfigService systemConfigService;
    private final GithubBindingService githubBindingService;

    /**
     * 获取用户列表
     */
    public IPage<UserVO> getUserList(Integer page, Integer size, String keyword, Integer status, List<String> restrictions) {
        Page<User> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<User> query = new LambdaQueryWrapper<>();
        
        if (status != null) {
            query.eq(User::getStatus, status);
        }
        
        if (keyword != null && !keyword.isEmpty()) {
            query.and(wrapper -> wrapper
                .like(User::getUsername, keyword)
                .or()
                .like(User::getEmail, keyword)
                .or()
                .eq(User::getUid, keyword)
            );
        }
        
        // 如果有功能限制过滤，需要关联查询UserRestriction表
        if (restrictions != null && !restrictions.isEmpty()) {
            // 查询满足所有限制条件的用户ID
            LambdaQueryWrapper<UserRestriction> restrictionQuery = new LambdaQueryWrapper<>();
            
            for (String restriction : restrictions) {
                switch (restriction) {
                    case "restrictRegisterDomain":
                        restrictionQuery.eq(UserRestriction::getRestrictRegisterDomain, 1);
                        break;
                    case "restrictTransferDomain":
                        restrictionQuery.eq(UserRestriction::getRestrictTransferDomain, 1);
                        break;
                    case "restrictSubmitTicket":
                        restrictionQuery.eq(UserRestriction::getRestrictSubmitTicket, 1);
                        break;
                    case "restrictDnsOperation":
                    case "restrictModifyDns":
                    case "restrictAddDeleteDns":
                        restrictionQuery.eq(UserRestriction::getRestrictModifyDns, 1);
                        restrictionQuery.eq(UserRestriction::getRestrictAddDeleteDns, 1);
                        break;
                    case "restrictModifyProfile":
                        restrictionQuery.eq(UserRestriction::getRestrictModifyProfile, 1);
                        break;
                }
            }
            
            List<UserRestriction> userRestrictions = userRestrictionMapper.selectList(restrictionQuery);
            List<Long> restrictedUserIds = userRestrictions.stream()
                .map(UserRestriction::getUserId)
                .distinct()
                .toList();
            
            if (!restrictedUserIds.isEmpty()) {
                query.in(User::getId, restrictedUserIds);
            } else {
                // 如果没有用户满足限制条件，返回空结果
                return new Page<>(page, size);
            }
        }
        
        query.orderByDesc(User::getId);
        
        IPage<User> result = userMapper.selectPage(pageParam, query);
        
        return result.convert(this::convertToVOWithStats);
    }

    private UserVO convertToVOWithStats(User user) {
        UserVO vo = BeanUtil.copyProperties(user, UserVO.class);
        
        // 统计数据
        Long domainCount = subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getUserId, user.getId()));
        vo.setDomainCount(domainCount);
        
        if (domainCount > 0) {
            List<Long> subdomainIds = subdomainMapper.selectList(new LambdaQueryWrapper<Subdomain>()
                    .select(Subdomain::getId)
                    .eq(Subdomain::getUserId, user.getId()))
                    .stream()
                    .map(Subdomain::getId)
                    .toList();
            if (!subdomainIds.isEmpty()) {
                vo.setDnsRecordCount(dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>()
                        .in(DnsRecord::getSubdomainId, subdomainIds)));
            } else {
                vo.setDnsRecordCount(0L);
            }
        } else {
            vo.setDnsRecordCount(0L);
        }
        
        return vo;
    }

    /**
     * 获取用户详情
     */
    public UserVO getUserDetail(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        UserVO vo = BeanUtil.copyProperties(user, UserVO.class);
        
        // 注册天数
        if (user.getRegisterTime() != null) {
            vo.setRegisteredDays(ChronoUnit.DAYS.between(user.getRegisterTime(), LocalDateTime.now()));
        }
        
        // 下次可修改邮箱时间
        if (user.getLastEmailChangeTime() != null) {
            int days = systemConfigService.getIntConfigValue("email_change_interval_days", 30);
            vo.setNextEmailChangeTime(user.getLastEmailChangeTime().plusDays(days));
        }

        // 统计数据
        Long domainCount = subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getUserId, userId));
        vo.setDomainCount(domainCount);
        
        if (domainCount > 0) {
            List<Long> subdomainIds = subdomainMapper.selectList(new LambdaQueryWrapper<Subdomain>()
                    .select(Subdomain::getId)
                    .eq(Subdomain::getUserId, userId))
                    .stream()
                    .map(Subdomain::getId)
                    .toList();
            if (!subdomainIds.isEmpty()) {
                vo.setDnsRecordCount(dnsRecordMapper.selectCount(new LambdaQueryWrapper<DnsRecord>()
                        .in(DnsRecord::getSubdomainId, subdomainIds)));
            } else {
                vo.setDnsRecordCount(0L);
            }
        } else {
            vo.setDnsRecordCount(0L);
        }
        
        vo.setTicketCount(ticketMapper.selectCount(new LambdaQueryWrapper<Ticket>().eq(Ticket::getUserId, userId)));
        vo.setOpenTicketCount(ticketMapper.selectCount(new LambdaQueryWrapper<Ticket>()
                .eq(Ticket::getUserId, userId)
                .in(Ticket::getStatus, 0, 1, 2))); // 假设 0,1,2 为开启状态

        // 扩展资料
        UserProfile profile = userProfileMapper.selectOne(new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));
        if (profile != null) {
            BeanUtil.copyProperties(profile, vo);
        }

        // 功能限制
        UserRestriction restriction = getUserRestriction(userId);
        if (restriction != null) {
            vo.setRestrictRegisterDomain(restriction.getRestrictRegisterDomain());
            vo.setRestrictTransferDomain(restriction.getRestrictTransferDomain());
            vo.setRestrictSubmitTicket(restriction.getRestrictSubmitTicket());
            vo.setRestrictModifyDns(restriction.getRestrictModifyDns());
            vo.setRestrictAddDeleteDns(restriction.getRestrictAddDeleteDns());
            vo.setRestrictModifyProfile(restriction.getRestrictModifyProfile());
            vo.setAdminNote(restriction.getAdminNote());
        }

        // GitHub OAuth 绑定
        vo.setGithubBinding(githubBindingService.getBindingDetail(userId));

        return vo;
    }

    /**
     * 更新用户状态（包含功能限制）
     */
    @Transactional(rollbackFor = Exception.class)
    @Caching(evict = {
            @CacheEvict(cacheNames = RedisCacheConfig.USER_STATUS_CACHE, key = "#userId"),
            @CacheEvict(cacheNames = RedisCacheConfig.USER_RESTRICTION_CACHE, key = "#userId"),
            @CacheEvict(cacheNames = RedisCacheConfig.USER_RESTRICTION_FLAG_CACHE, allEntries = true),
            @CacheEvict(cacheNames = RedisCacheConfig.USER_PROFILE_CACHE, key = "#userId")
    })
    public void updateUserStatus(Long userId, UserStatusRequest request) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if ((Integer.valueOf(1).equals(request.getStatus()) || Integer.valueOf(2).equals(request.getStatus()))
                && !StringUtils.hasText(request.getBanReason())) {
            throw new BusinessException(400, "冻结或封禁账号时必须填写原因");
        }
        if (request.getDomainLimit() == null || request.getDomainLimit() < 0) {
            throw new BusinessException(400, "域名数量上限必须大于或等于0");
        }
        
        Integer oldStatus = user.getStatus();
        String oldReason = user.getBanReason();
        String newReason = request.getStatus() == 0 ? null : request.getBanReason().trim();
        boolean changed = !java.util.Objects.equals(oldStatus, request.getStatus())
                || !java.util.Objects.equals(oldReason, newReason);

        user.setStatus(request.getStatus());
        user.setBanReason(newReason);
        user.setDomainLimit(request.getDomainLimit());
        userMapper.updateById(user);

        // 更新功能限制
        UserRestrictionRequest restrictionRequest = new UserRestrictionRequest();
        BeanUtil.copyProperties(request, restrictionRequest);
        // 手动映射 DNS 操作限制
        if (request.getRestrictDnsOperation() != null) {
            restrictionRequest.setRestrictModifyDns(request.getRestrictDnsOperation());
            restrictionRequest.setRestrictAddDeleteDns(request.getRestrictDnsOperation());
        }
        updateUserRestriction(userId, restrictionRequest);

        if (!changed) {
            return;
        }

        notificationService.notifyUserByTemplate(
                user.getId(),
                "account_status_changed",
                java.util.Map.of(
                        "username", user.getUsername(),
                        "oldStatusText", getStatusText(oldStatus),
                        "newStatusText", getStatusText(request.getStatus()),
                        "reason", StringUtils.hasText(newReason) ? newReason : "无",
                        "oldReason", StringUtils.hasText(oldReason) ? oldReason : "无"
                ),
                "account_status_changed"
        );
    }

    private String getStatusText(Integer status) {
        if (Integer.valueOf(1).equals(status)) {
            return "冻结";
        }
        if (Integer.valueOf(2).equals(status)) {
            return "封禁";
        }
        return "正常";
    }

    /**
     * 获取用户限制
     */
    public UserRestriction getUserRestriction(Long userId) {
        LambdaQueryWrapper<UserRestriction> query = new LambdaQueryWrapper<>();
        query.eq(UserRestriction::getUserId, userId);
        UserRestriction restriction = userRestrictionMapper.selectOne(query);
        if (restriction == null) {
            return null;
        }
        Integer dnsRestricted = (Integer.valueOf(1).equals(restriction.getRestrictModifyDns())
                || Integer.valueOf(1).equals(restriction.getRestrictAddDeleteDns())) ? 1 : 0;
        restriction.setRestrictModifyDns(dnsRestricted);
        restriction.setRestrictAddDeleteDns(dnsRestricted);
        return restriction;
    }

    /**
     * 更新用户限制
     */
    @Transactional(rollbackFor = Exception.class)
    @Caching(evict = {
            @CacheEvict(cacheNames = RedisCacheConfig.USER_RESTRICTION_CACHE, key = "#userId"),
            @CacheEvict(cacheNames = RedisCacheConfig.USER_RESTRICTION_FLAG_CACHE, allEntries = true),
            @CacheEvict(cacheNames = RedisCacheConfig.USER_PROFILE_CACHE, key = "#userId")
    })
    public void updateUserRestriction(Long userId, UserRestrictionRequest request) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        LambdaQueryWrapper<UserRestriction> query = new LambdaQueryWrapper<>();
        query.eq(UserRestriction::getUserId, userId);
        UserRestriction restriction = userRestrictionMapper.selectOne(query);
        int dnsRestricted = Integer.valueOf(1).equals(request.getRestrictModifyDns()) || Integer.valueOf(1).equals(request.getRestrictAddDeleteDns()) ? 1 : 0;

        if (restriction == null) {
            restriction = new UserRestriction();
            restriction.setUserId(userId);
            BeanUtil.copyProperties(request, restriction);
            restriction.setRestrictModifyDns(dnsRestricted);
            restriction.setRestrictAddDeleteDns(dnsRestricted);
            if (!StringUtils.hasText(restriction.getAdminNote())) {
                restriction.setAdminNote(null);
            }
            userRestrictionMapper.insert(restriction);
        } else {
            BeanUtil.copyProperties(request, restriction);
            restriction.setRestrictModifyDns(dnsRestricted);
            restriction.setRestrictAddDeleteDns(dnsRestricted);
            if (!StringUtils.hasText(restriction.getAdminNote())) {
                restriction.setAdminNote(null);
            }
            userRestrictionMapper.updateById(restriction);
        }
    }
}
