package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.entity.UserRestriction;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.mapper.UserRestrictionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserRestrictionService {

    public static final String TRANSFER_DENIED_MESSAGE = "restriction.transfer";
    public static final String APPLY_DENIED_MESSAGE = "restriction.apply";
    public static final String TICKET_DENIED_MESSAGE = "restriction.ticket";
    public static final String DNS_DENIED_MESSAGE = "restriction.dns";
    public static final String PROFILE_DENIED_MESSAGE = "restriction.profile";

    private final UserRestrictionMapper userRestrictionMapper;
    private final UserMapper userMapper;
    private final ObjectProvider<UserRestrictionService> selfProvider;

    @Cacheable(cacheNames = RedisCacheConfig.USER_RESTRICTION_CACHE, key = "#userId", unless = "#result == null")
    public UserRestriction getRestriction(Long userId) {
        return userRestrictionMapper.selectOne(new LambdaQueryWrapper<UserRestriction>()
                .eq(UserRestriction::getUserId, userId));
    }

    @Cacheable(cacheNames = RedisCacheConfig.USER_RESTRICTION_FLAG_CACHE, key = "'transfer:' + #userId")
    public boolean isTransferRestricted(Long userId) {
        UserRestriction restriction = self().getRestriction(userId);
        return restriction != null && Integer.valueOf(1).equals(restriction.getRestrictTransferDomain());
    }

    @Cacheable(cacheNames = RedisCacheConfig.USER_RESTRICTION_FLAG_CACHE, key = "'register:' + #userId")
    public boolean isRegisterRestricted(Long userId) {
        UserRestriction restriction = self().getRestriction(userId);
        return restriction != null && Integer.valueOf(1).equals(restriction.getRestrictRegisterDomain());
    }

    @Cacheable(cacheNames = RedisCacheConfig.USER_RESTRICTION_FLAG_CACHE, key = "'ticket:' + #userId")
    public boolean isTicketRestricted(Long userId) {
        UserRestriction restriction = self().getRestriction(userId);
        return restriction != null && Integer.valueOf(1).equals(restriction.getRestrictSubmitTicket());
    }

    @Cacheable(cacheNames = RedisCacheConfig.USER_RESTRICTION_FLAG_CACHE, key = "'dns:' + #userId")
    public boolean isDnsRestricted(Long userId) {
        UserRestriction restriction = self().getRestriction(userId);
        if (restriction == null) {
            return false;
        }
        return Integer.valueOf(1).equals(restriction.getRestrictModifyDns())
                || Integer.valueOf(1).equals(restriction.getRestrictAddDeleteDns());
    }

    @Cacheable(cacheNames = RedisCacheConfig.USER_RESTRICTION_FLAG_CACHE, key = "'profile:' + #userId")
    public boolean isProfileRestricted(Long userId) {
        UserRestriction restriction = self().getRestriction(userId);
        return restriction != null && Integer.valueOf(1).equals(restriction.getRestrictModifyProfile());
    }

    public void assertCanTransfer(Long userId) {
        assertUserNormal(userId);
        if (self().isTransferRestricted(userId)) {
            throw BusinessException.keyed(403, TRANSFER_DENIED_MESSAGE);
        }
    }

    public void assertCanApplyDomain(Long userId) {
        assertUserNormal(userId);
        if (self().isRegisterRestricted(userId)) {
            throw BusinessException.keyed(403, APPLY_DENIED_MESSAGE);
        }
    }

    public void assertCanSubmitTicket(Long userId) {
        assertUserNormal(userId);
        if (self().isTicketRestricted(userId)) {
            throw BusinessException.keyed(403, TICKET_DENIED_MESSAGE);
        }
    }

    public void assertCanOperateDns(Long userId) {
        assertUserNormal(userId);
        if (self().isDnsRestricted(userId)) {
            throw BusinessException.keyed(403, DNS_DENIED_MESSAGE);
        }
    }

    public void assertCanModifyProfile(Long userId) {
        assertUserNormal(userId);
        if (self().isProfileRestricted(userId)) {
            throw BusinessException.keyed(403, PROFILE_DENIED_MESSAGE);
        }
    }

    public void assertUserNormal(Long userId) {
        User user = self().getUserForRestrictionCheck(userId);
        if (user == null) {
            throw BusinessException.keyed(404, "user.not_found");
        }
        if (user.getStatus() == null || user.getStatus() != 0) {
            throw BusinessException.keyed(403, "account.status_invalid");
        }
    }

    @Cacheable(cacheNames = RedisCacheConfig.USER_STATUS_CACHE, key = "#userId", unless = "#result == null")
    public User getUserForRestrictionCheck(Long userId) {
        return userMapper.selectById(userId);
    }

    private UserRestrictionService self() {
        return selfProvider.getObject();
    }
}
