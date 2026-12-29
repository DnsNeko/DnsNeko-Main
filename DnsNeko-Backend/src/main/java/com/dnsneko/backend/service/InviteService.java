package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.entity.InviteRecord;
import com.dnsneko.backend.entity.StarTransaction;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.InviteRecordMapper;
import com.dnsneko.backend.mapper.StarTransactionMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.vo.InviteRecordPageVO;
import com.dnsneko.backend.vo.InviteRecordVO;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * 邀请服务
 */
@Service
@RequiredArgsConstructor
public class InviteService {

    private static final DateTimeFormatter INVITE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SystemConfigService systemConfigService;
    private final UserMapper userMapper;
    private final InviteRecordMapper inviteRecordMapper;
    private final StarTransactionMapper starTransactionMapper;
    private final ShopCacheService shopCacheService;

    public boolean isInviteEnabled() {
        return "true".equalsIgnoreCase(systemConfigService.getConfigValue("shop_invite_enabled"));
    }

    public boolean isInviteFeatureAvailable() {
        return "true".equalsIgnoreCase(systemConfigService.getConfigValue("shop_enabled")) && isInviteEnabled();
    }

    public int getInviteStarsInviter() {
        return systemConfigService.getIntConfigValue("shop_invite_stars_inviter", 10);
    }

    public int getInviteStarsInvitee() {
        return systemConfigService.getIntConfigValue("shop_invite_stars_invitee", 5);
    }

    /**
     * 注册时校验邀请码，返回邀请人；邀请码为空时返回 null
     */
    public User resolveInviterForRegister(String inviteCode) {
        String normalized = normalizeInviteCode(inviteCode);
        if (!StringUtils.hasText(normalized)) {
            return null;
        }
        if (!isInviteFeatureAvailable()) {
            throw BusinessException.keyed(400, "invite.disabled");
        }
        User inviter = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUid, normalized)
                .eq(User::getDeleted, 0));
        if (inviter == null) {
            throw BusinessException.keyed(400, "invite.code_not_found");
        }
        if (inviter.getStatus() != null && inviter.getStatus() != 0) {
            throw BusinessException.keyed(400, "invite.code_not_found");
        }
        return inviter;
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.SHOP_INVITE_RECORDS_CACHE, allEntries = true)
    public void processInviteReward(User inviter, User invitee) {
        if (inviter == null || invitee == null || inviter.getId().equals(invitee.getId())) {
            return;
        }

        int starsInviter = getInviteStarsInviter();
        int starsInvitee = getInviteStarsInvitee();
        if (starsInviter < 0 || starsInvitee < 0) {
            throw BusinessException.keyed(500, "invite.reward_invalid");
        }
        if (starsInviter == 0 && starsInvitee == 0) {
            return;
        }

        InviteRecord record = new InviteRecord();
        record.setInviterId(inviter.getId());
        record.setInviteeId(invitee.getId());
        record.setInviteeUsername(invitee.getUsername());
        record.setStarsInviter(starsInviter);
        record.setStarsInvitee(starsInvitee);
        inviteRecordMapper.insert(record);

        if (starsInviter > 0) {
            StarTransaction inviterTx = createInviteTransaction(
                    inviter.getId(),
                    starsInviter,
                    "邀请奖励",
                    "邀请用户 " + maskUsername(invitee.getUsername()) + " 注册成功",
                    record.getId()
            );
            record.setInviterTransactionId(inviterTx.getId());

            int currentStars = inviter.getStars() != null ? inviter.getStars() : 0;
            inviter.setStars(currentStars + starsInviter);
            userMapper.updateById(inviter);
        }

        if (starsInvitee > 0) {
            StarTransaction inviteeTx = createInviteTransaction(
                    invitee.getId(),
                    starsInvitee,
                    "邀请注册奖励",
                    "使用邀请码注册成功",
                    record.getId()
            );
            record.setInviteeTransactionId(inviteeTx.getId());

            int currentStars = invitee.getStars() != null ? invitee.getStars() : 0;
            invitee.setStars(currentStars + starsInvitee);
            userMapper.updateById(invitee);
        }

        inviteRecordMapper.updateById(record);

        shopCacheService.evictUserShopCaches(inviter.getId());
        shopCacheService.evictUserShopCaches(invitee.getId());
    }

    public long countInvitedUsers(Long inviterId) {
        return inviteRecordMapper.selectCount(new LambdaQueryWrapper<InviteRecord>()
                .eq(InviteRecord::getInviterId, inviterId));
    }

    public int sumInviterStars(Long inviterId) {
        List<InviteRecord> records = inviteRecordMapper.selectList(new LambdaQueryWrapper<InviteRecord>()
                .eq(InviteRecord::getInviterId, inviterId)
                .select(InviteRecord::getStarsInviter));
        return records.stream()
                .mapToInt(r -> r.getStarsInviter() != null ? r.getStarsInviter() : 0)
                .sum();
    }

    @Cacheable(
            cacheNames = RedisCacheConfig.SHOP_INVITE_RECORDS_CACHE,
            key = "#inviterId + ':' + #page + ':' + #size"
    )
    public InviteRecordPageVO getInviteRecords(Long inviterId, Integer page, Integer size) {
        Page<InviteRecord> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<InviteRecord> query = new LambdaQueryWrapper<>();
        query.eq(InviteRecord::getInviterId, inviterId);
        query.orderByDesc(InviteRecord::getId);
        IPage<InviteRecord> result = inviteRecordMapper.selectPage(pageParam, query);

        InviteRecordPageVO vo = new InviteRecordPageVO();
        vo.setTotalInvited(countInvitedUsers(inviterId));
        vo.setTotalStarsEarned(sumInviterStars(inviterId));
        vo.setTotal(result.getTotal());
        vo.setCurrent(result.getCurrent());
        vo.setSize(result.getSize());
        vo.setPages(result.getPages());
        vo.setRecords(result.getRecords().stream().map(this::toRecordVO).toList());
        return vo;
    }

    public static String maskUsername(String username) {
        if (!StringUtils.hasText(username)) {
            return "***";
        }
        String s = username.trim();
        int len = s.length();
        if (len <= 1) {
            return "*";
        }
        if (len == 2) {
            return s.charAt(0) + "*";
        }
        return s.charAt(0) + "*".repeat(len - 2) + s.charAt(len - 1);
    }

    private InviteRecordVO toRecordVO(InviteRecord record) {
        InviteRecordVO vo = new InviteRecordVO();
        vo.setId(record.getId());
        vo.setInviteeUsername(maskUsername(record.getInviteeUsername()));
        vo.setInvitedAt(record.getCreatedAt() != null ? record.getCreatedAt().format(INVITE_TIME_FORMATTER) : null);
        vo.setStarsEarned(record.getStarsInviter() != null ? record.getStarsInviter() : 0);
        return vo;
    }

    private StarTransaction createInviteTransaction(Long userId, int amount, String title,
                                                     String description, Long inviteRecordId) {
        StarTransaction transaction = new StarTransaction();
        transaction.setUserId(userId);
        transaction.setTransactionType(1);
        transaction.setStatus(1);
        transaction.setAmount(amount);
        transaction.setTitle(title);
        transaction.setDescription(description);
        transaction.setRefType("invite");
        transaction.setRefId(inviteRecordId);
        starTransactionMapper.insert(transaction);
        return transaction;
    }

    private String normalizeInviteCode(String inviteCode) {
        if (!StringUtils.hasText(inviteCode)) {
            return null;
        }
        return inviteCode.trim().toUpperCase(Locale.ROOT);
    }
}
