package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.entity.UserProfile;
import com.dnsneko.backend.mapper.UserProfileMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class NotificationPreferenceService {

    public static final int MAIL_PUSH_ALL = 0;
    public static final int MAIL_PUSH_IMPORTANT_ONLY = 1;
    public static final int MAIL_PUSH_DISABLED = 2;

    private static final Set<String> NON_IMPORTANT_MAIL_EVENTS = Set.of(
            "login_success",
            "ticket_create",
            "domain_apply",
            "ticket_closed"
    );

    private final UserProfileMapper userProfileMapper;

    @Cacheable(cacheNames = RedisCacheConfig.USER_MAIL_PREFERENCE_CACHE, key = "#userId == null ? 'anonymous' : #userId", unless = "#result == null")
    public int getMailPushPreference(Long userId) {
        if (userId == null) {
            return MAIL_PUSH_ALL;
        }
        UserProfile profile = userProfileMapper.selectOne(new LambdaQueryWrapper<UserProfile>()
                .eq(UserProfile::getUserId, userId)
                .last("limit 1"));
        if (profile == null || profile.getMailPushPreference() == null) {
            return MAIL_PUSH_ALL;
        }
        return profile.getMailPushPreference();
    }

    public boolean canSendSystemMail(Long userId, String eventKey, boolean backendEnabled) {
        if (!backendEnabled) {
            return false;
        }
        int preference = getMailPushPreference(userId);
        if (preference == MAIL_PUSH_DISABLED) {
            return false;
        }
        if (preference == MAIL_PUSH_IMPORTANT_ONLY) {
            return !NON_IMPORTANT_MAIL_EVENTS.contains(eventKey);
        }
        return true;
    }

    public boolean canSendManualMail(Long userId) {
        return getMailPushPreference(userId) != MAIL_PUSH_DISABLED;
    }
}
