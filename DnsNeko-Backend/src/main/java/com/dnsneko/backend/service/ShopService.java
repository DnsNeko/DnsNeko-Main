package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.dto.PromotionReviewRequest;
import com.dnsneko.backend.dto.PromotionSubmitRequest;
import com.dnsneko.backend.dto.PurchaseDomainQuotaRequest;
import com.dnsneko.backend.dto.PurchaseDomainRenewRequest;
import com.dnsneko.backend.entity.PromotionSubmission;
import com.dnsneko.backend.entity.StarTransaction;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.constant.DomainStatusConstants;
import com.dnsneko.backend.mapper.PromotionSubmissionMapper;
import com.dnsneko.backend.mapper.StarTransactionMapper;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.vo.InviteRecordPageVO;
import com.dnsneko.backend.vo.PromotionSubmissionVO;
import com.dnsneko.backend.vo.ShopOverviewVO;
import com.dnsneko.backend.vo.ShopProductVO;
import com.dnsneko.backend.vo.ShopRenewableDomainVO;
import com.dnsneko.backend.vo.StarTransactionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商店服务
 */
@Service
@RequiredArgsConstructor
public class ShopService {

    private static final DateTimeFormatter SUBMIT_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String PRODUCT_DOMAIN_QUOTA = "domain_quota";
    private static final String PRODUCT_DOMAIN_RENEW = "domain_renew";
    private static final String PRODUCT_SELF_VERIFICATION_UNLOCK = "self_verification_unlock";

    private final SystemConfigService systemConfigService;
    private final UserMapper userMapper;
    private final SubdomainMapper subdomainMapper;
    private final StarTransactionMapper starTransactionMapper;
    private final PromotionSubmissionMapper promotionSubmissionMapper;
    private final ShopCacheService shopCacheService;
    private final NotificationService notificationService;
    private final AdminMailNotificationService adminMailNotificationService;
    private final DomainService domainService;
    private final UserUnlockService userUnlockService;
    private final InviteService inviteService;

    public boolean isShopEnabled() {
        return "true".equalsIgnoreCase(systemConfigService.getConfigValue("shop_enabled"));
    }

    public boolean isPromotionEnabled() {
        return "true".equalsIgnoreCase(systemConfigService.getConfigValue("shop_promotion_enabled"));
    }

    public boolean isInviteEnabled() {
        return inviteService.isInviteEnabled();
    }

    private void ensureShopEnabled() {
        if (!isShopEnabled()) {
            throw BusinessException.keyed(403, "shop.disabled");
        }
    }

    private void ensurePromotionEnabled() {
        ensureShopEnabled();
        if (!isPromotionEnabled()) {
            throw BusinessException.keyed(403, "shop.promotion.disabled");
        }
    }

    @Cacheable(cacheNames = RedisCacheConfig.SHOP_OVERVIEW_CACHE, key = "#userId")
    public ShopOverviewVO getOverview(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.keyed(404, "user.not_found");
        }

        ShopOverviewVO vo = new ShopOverviewVO();
        vo.setStars(user.getStars() != null ? user.getStars() : 0);
        vo.setStarsSpent(user.getStarsSpent() != null ? user.getStarsSpent() : 0);
        vo.setDomainLimit(user.getDomainLimit());
        vo.setDomainCount(subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getUserId, userId)));
        vo.setSelfVerificationUnlocked(userUnlockService.isSelfVerificationUnlocked(userId));
        vo.setShopEnabled(isShopEnabled());
        vo.setPromotionEnabled(isPromotionEnabled());
        vo.setPromotionStarsMin(systemConfigService.getIntConfigValue("shop_promotion_stars_min", 5));
        vo.setPromotionStarsMax(systemConfigService.getIntConfigValue("shop_promotion_stars_max", 20));
        vo.setInviteEnabled(isShopEnabled() && isInviteEnabled());
        vo.setInviteCode(user.getUid());
        vo.setInviteCount(inviteService.countInvitedUsers(userId));
        vo.setInviteStarsEarned(inviteService.sumInviterStars(userId));
        vo.setInviteStarsInviter(inviteService.getInviteStarsInviter());
        vo.setInviteStarsInvitee(inviteService.getInviteStarsInvitee());
        vo.setProducts(buildProducts(userId));
        return vo;
    }

    public InviteRecordPageVO getInviteRecords(Long userId, Integer page, Integer size) {
        ensureShopEnabled();
        if (!isInviteEnabled()) {
            throw BusinessException.keyed(403, "invite.disabled");
        }
        return inviteService.getInviteRecords(userId, page, size);
    }

    private List<ShopProductVO> buildProducts(Long userId) {
        boolean unlocked = userUnlockService.isSelfVerificationUnlocked(userId);
        List<ShopProductVO> products = new ArrayList<>();

        ShopProductVO quota = new ShopProductVO();
        quota.setId(PRODUCT_DOMAIN_QUOTA);
        quota.setPrice(systemConfigService.getIntConfigValue("shop_price_domain_quota", 50));
        quota.setPriceUnit("per_slot");
        quota.setDisabled(false);
        products.add(quota);

        ShopProductVO renew = new ShopProductVO();
        renew.setId(PRODUCT_DOMAIN_RENEW);
        renew.setPrice(systemConfigService.getIntConfigValue("shop_price_domain_renew_year", 30));
        renew.setPriceUnit("per_domain_year");
        renew.setDisabled(false);
        products.add(renew);

        ShopProductVO unlock = new ShopProductVO();
        unlock.setId(PRODUCT_SELF_VERIFICATION_UNLOCK);
        unlock.setPrice(systemConfigService.getIntConfigValue("shop_price_self_verification_unlock", 100));
        unlock.setPriceUnit("once");
        unlock.setDisabled(unlocked);
        products.add(unlock);

        return products;
    }

    public List<ShopRenewableDomainVO> getRenewableDomains(Long userId) {
        ensureShopEnabled();
        LambdaQueryWrapper<Subdomain> query = new LambdaQueryWrapper<>();
        query.eq(Subdomain::getUserId, userId);
        query.in(Subdomain::getStatus, DomainStatusConstants.NORMAL, DomainStatusConstants.FORBIDDEN);
        query.orderByDesc(Subdomain::getId);
        return subdomainMapper.selectList(query).stream().map(sub -> {
            ShopRenewableDomainVO vo = new ShopRenewableDomainVO();
            vo.setId(sub.getId());
            vo.setDomain(sub.getFullDomain());
            vo.setStatus(sub.getStatus());
            vo.setExpireTime(sub.getExpireTime());
            return vo;
        }).collect(Collectors.toList());
    }

    @Cacheable(
            cacheNames = RedisCacheConfig.SHOP_USER_TRANSACTIONS_CACHE,
            key = "#userId + ':' + #page + ':' + #size + ':' + (#filterType != null ? #filterType : 'all')"
    )
    public IPage<StarTransactionVO> getUserTransactions(Long userId, Integer page, Integer size, String filterType) {
        ensureShopEnabled();
        return queryTransactions(page, size, filterType, userId, null, null);
    }

    public IPage<StarTransactionVO> getAdminTransactions(Integer page, Integer size, String filterType,
                                                          String username, Integer minAmount, Integer maxAmount) {
        Long userId = null;
        if (StringUtils.hasText(username)) {
            User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                    .eq(User::getUsername, username.trim()));
            if (user == null) {
                Page<StarTransactionVO> empty = new Page<>(page, size);
                empty.setTotal(0);
                return empty;
            }
            userId = user.getId();
        }
        return queryTransactions(page, size, filterType, userId, minAmount, maxAmount);
    }

    private IPage<StarTransactionVO> queryTransactions(Integer page, Integer size, String filterType,
                                                        Long userId, Integer minAmount, Integer maxAmount) {
        Page<StarTransaction> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<StarTransaction> query = new LambdaQueryWrapper<>();
        if (userId != null) {
            query.eq(StarTransaction::getUserId, userId);
        }
        applyFilterType(query, filterType);
        if (minAmount != null) {
            query.ge(StarTransaction::getAmount, minAmount);
        }
        if (maxAmount != null) {
            query.le(StarTransaction::getAmount, maxAmount);
        }
        query.orderByDesc(StarTransaction::getId);
        IPage<StarTransaction> result = starTransactionMapper.selectPage(pageParam, query);
        return enrichTransactionPage(result);
    }

    private void applyFilterType(LambdaQueryWrapper<StarTransaction> query, String filterType) {
        if (!StringUtils.hasText(filterType) || "all".equalsIgnoreCase(filterType)) {
            return;
        }
        switch (filterType.toLowerCase()) {
            case "increase" -> query.eq(StarTransaction::getTransactionType, 1).eq(StarTransaction::getStatus, 1);
            case "decrease" -> query.eq(StarTransaction::getTransactionType, 2).eq(StarTransaction::getStatus, 1);
            case "other" -> query.and(w -> w.eq(StarTransaction::getStatus, 0).or().eq(StarTransaction::getStatus, 2));
            default -> { }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.SHOP_USER_TRANSACTIONS_CACHE, allEntries = true)
    public void submitPromotion(Long userId, PromotionSubmitRequest request) {
        ensurePromotionEnabled();

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.keyed(404, "user.not_found");
        }

        long pendingCount = promotionSubmissionMapper.selectCount(new LambdaQueryWrapper<PromotionSubmission>()
                .eq(PromotionSubmission::getUserId, userId)
                .eq(PromotionSubmission::getStatus, 0));
        if (pendingCount >= 5) {
            throw BusinessException.keyed(400, "shop.promotion.pending_review_limit");
        }

        String workUrl = request.getWorkUrl().trim();
        LocalDateTime submitTime = LocalDateTime.now();

        StarTransaction transaction = new StarTransaction();
        transaction.setUserId(userId);
        transaction.setTransactionType(3);
        transaction.setStatus(0);
        transaction.setAmount(0);
        transaction.setTitle("推广作品提交");
        transaction.setDescription(workUrl);
        transaction.setRefType("promotion");
        starTransactionMapper.insert(transaction);

        PromotionSubmission submission = new PromotionSubmission();
        submission.setUserId(userId);
        submission.setWorkUrl(workUrl);
        submission.setStatus(0);
        submission.setTransactionId(transaction.getId());
        promotionSubmissionMapper.insert(submission);

        transaction.setRefId(submission.getId());
        starTransactionMapper.updateById(transaction);

        shopCacheService.evictUserShopCache(userId);

        adminMailNotificationService.notifyByTemplate(
                "admin_shop_promotion_submit_notice_mail",
                Map.of(
                        "username", user.getUsername(),
                        "email", user.getEmail(),
                        "workUrl", workUrl,
                        "submitTime", submitTime.format(SUBMIT_TIME_FORMATTER)
                ),
                "admin_shop_promotion_submit_notice"
        );
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.SHOP_USER_TRANSACTIONS_CACHE, allEntries = true)
    public void purchaseDomainQuota(Long userId, PurchaseDomainQuotaRequest request) {
        ensureShopEnabled();
        User user = requireUser(userId);
        int unitPrice = systemConfigService.getIntConfigValue("shop_price_domain_quota", 50);
        int quantity = request.getQuantity();
        int totalCost = unitPrice * quantity;
        deductStars(user, totalCost);

        int currentLimit = user.getDomainLimit() != null ? user.getDomainLimit() : 0;
        user.setDomainLimit(currentLimit + quantity);
        userMapper.updateById(user);

        createPurchaseTransaction(userId, totalCost, "购买域名数量上限",
                "提升 " + quantity + " 个域名数量上限，单价 " + unitPrice + " Stars",
                PRODUCT_DOMAIN_QUOTA);
        shopCacheService.evictUserShopCache(userId);
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.SHOP_USER_TRANSACTIONS_CACHE, allEntries = true)
    public void purchaseDomainRenew(Long userId, PurchaseDomainRenewRequest request) {
        ensureShopEnabled();
        User user = requireUser(userId);
        int unitPrice = systemConfigService.getIntConfigValue("shop_price_domain_renew_year", 30);
        int years = request.getYears();

        LinkedHashSet<Long> uniqueIds = new LinkedHashSet<>(request.getDomainIds());
        if (uniqueIds.isEmpty()) {
            throw BusinessException.keyed(400, "domain.renew.select_required");
        }

        int totalCost = unitPrice * uniqueIds.size() * years;
        deductStars(user, totalCost);

        List<String> renewedDomains = new ArrayList<>();
        for (Long domainId : uniqueIds) {
            Subdomain subdomain = subdomainMapper.selectById(domainId);
            if (subdomain == null || !subdomain.getUserId().equals(userId)) {
                throw BusinessException.keyed(400, "domain.not_found_or_forbidden");
            }
            if (subdomain.getStatus() != DomainStatusConstants.NORMAL
                    && subdomain.getStatus() != DomainStatusConstants.FORBIDDEN) {
                throw BusinessException.keyed(400, "domain.renew.domain_status_not_renewable", subdomain.getFullDomain());
            }
            domainService.renewDomainByShop(domainId, userId, years);
            renewedDomains.add(subdomain.getFullDomain());
        }

        createPurchaseTransaction(userId, totalCost, "购买域名提前续期",
                "续期 " + renewedDomains.size() + " 个域名，每个 " + years + " 年，单价 "
                        + unitPrice + " Stars/域名/年。域名：" + String.join(", ", renewedDomains),
                PRODUCT_DOMAIN_RENEW);
        shopCacheService.evictUserShopCache(userId);
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.SHOP_USER_TRANSACTIONS_CACHE, allEntries = true)
    public void purchaseSelfVerificationUnlock(Long userId) {
        ensureShopEnabled();
        User user = requireUser(userId);
        if (userUnlockService.isSelfVerificationUnlocked(userId)) {
            throw BusinessException.keyed(400, "shop.self_service.already_unlocked");
        }

        int totalCost = systemConfigService.getIntConfigValue("shop_price_self_verification_unlock", 100);
        deductStars(user, totalCost);
        userUnlockService.unlockSelfVerification(userId);

        createPurchaseTransaction(userId, totalCost, "解锁自助验证",
                "购买解锁自助验证功能，花费 " + totalCost + " Stars",
                PRODUCT_SELF_VERIFICATION_UNLOCK);
        shopCacheService.evictUserShopCache(userId);
        shopCacheService.evictSelfVerificationUnlockCache(userId);
    }

    private User requireUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.keyed(404, "user.not_found");
        }
        return user;
    }

    private void deductStars(User user, int amount) {
        if (amount < 1) {
            throw BusinessException.keyed(400, "shop.purchase.invalid_amount");
        }
        int stars = user.getStars() != null ? user.getStars() : 0;
        if (stars < amount) {
            throw BusinessException.keyed(400, "shop.stars.insufficient");
        }
        user.setStars(stars - amount);
        user.setStarsSpent((user.getStarsSpent() != null ? user.getStarsSpent() : 0) + amount);
        userMapper.updateById(user);
    }

    private void createPurchaseTransaction(Long userId, int amount, String title, String description, String productType) {
        StarTransaction transaction = new StarTransaction();
        transaction.setUserId(userId);
        transaction.setTransactionType(2);
        transaction.setStatus(1);
        transaction.setAmount(amount);
        transaction.setTitle(title);
        transaction.setDescription(description);
        transaction.setRefType("purchase");
        starTransactionMapper.insert(transaction);
    }

    public IPage<PromotionSubmissionVO> getPromotionSubmissions(Integer page, Integer size, Integer status,
                                                                 String username) {
        Page<PromotionSubmission> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<PromotionSubmission> query = new LambdaQueryWrapper<>();
        if (status != null) {
            query.eq(PromotionSubmission::getStatus, status);
        }
        if (StringUtils.hasText(username)) {
            User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                    .eq(User::getUsername, username.trim()));
            if (user == null) {
                Page<PromotionSubmissionVO> empty = new Page<>(page, size);
                empty.setTotal(0);
                return empty;
            }
            query.eq(PromotionSubmission::getUserId, user.getId());
        }
        query.orderByDesc(PromotionSubmission::getId);
        IPage<PromotionSubmission> result = promotionSubmissionMapper.selectPage(pageParam, query);

        Set<Long> userIds = result.getRecords().stream().map(PromotionSubmission::getUserId).collect(Collectors.toSet());
        Map<Long, String> usernameMap = userIds.isEmpty() ? Map.of() :
                userMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(User::getId, User::getUsername));

        return result.convert(sub -> {
            PromotionSubmissionVO vo = new PromotionSubmissionVO();
            vo.setId(sub.getId());
            vo.setUserId(sub.getUserId());
            vo.setUsername(usernameMap.get(sub.getUserId()));
            vo.setWorkUrl(sub.getWorkUrl());
            vo.setStatus(sub.getStatus());
            vo.setStarsAwarded(sub.getStarsAwarded());
            vo.setRejectReason(sub.getRejectReason());
            vo.setTransactionId(sub.getTransactionId());
            vo.setCreatedAt(sub.getCreatedAt());
            vo.setReviewedAt(sub.getReviewedAt());
            return vo;
        });
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = RedisCacheConfig.SHOP_USER_TRANSACTIONS_CACHE, allEntries = true)
    public void reviewPromotion(Long adminId, Long submissionId, PromotionReviewRequest request) {
        PromotionSubmission submission = promotionSubmissionMapper.selectById(submissionId);
        if (submission == null) {
            throw BusinessException.keyed(404, "shop.promotion.not_found");
        }
        if (submission.getStatus() != 0) {
            throw BusinessException.keyed(400, "shop.promotion.already_reviewed");
        }

        StarTransaction transaction = starTransactionMapper.selectById(submission.getTransactionId());
        if (transaction == null) {
            throw BusinessException.keyed(404, "shop.transaction.not_found");
        }

        User user = userMapper.selectById(submission.getUserId());
        if (user == null) {
            throw BusinessException.keyed(404, "user.not_found");
        }

        if (Boolean.TRUE.equals(request.getApproved())) {
            if (request.getStarsAmount() == null || request.getStarsAmount() < 1) {
                throw BusinessException.keyed(400, "shop.stars.amount_required");
            }
            int min = systemConfigService.getIntConfigValue("shop_promotion_stars_min", 5);
            int max = systemConfigService.getIntConfigValue("shop_promotion_stars_max", 20);
            if (request.getStarsAmount() < min || request.getStarsAmount() > max) {
                throw BusinessException.keyed(400, "shop.stars.amount_range", min, max);
            }

            submission.setStatus(1);
            submission.setStarsAwarded(request.getStarsAmount());
            submission.setReviewedBy(adminId);
            submission.setReviewedAt(LocalDateTime.now());
            promotionSubmissionMapper.updateById(submission);

            transaction.setTransactionType(1);
            transaction.setStatus(1);
            transaction.setAmount(request.getStarsAmount());
            transaction.setTitle("推广作品审核通过");
            starTransactionMapper.updateById(transaction);

            int currentStars = user.getStars() != null ? user.getStars() : 0;
            user.setStars(currentStars + request.getStarsAmount());
            userMapper.updateById(user);

            shopCacheService.evictUserShopCache(submission.getUserId());

            notificationService.notifyUserByTemplate(
                    submission.getUserId(),
                    "shop_promotion_approved",
                    Map.of(
                            "workUrl", submission.getWorkUrl(),
                            "starsAmount", String.valueOf(request.getStarsAmount())
                    ),
                    "shop_promotion_review_result"
            );
        } else {
            if (!StringUtils.hasText(request.getRejectReason())) {
                throw BusinessException.keyed(400, "shop.promotion.reject_reason_required");
            }

            String rejectReason = request.getRejectReason().trim();

            submission.setStatus(2);
            submission.setRejectReason(rejectReason);
            submission.setReviewedBy(adminId);
            submission.setReviewedAt(LocalDateTime.now());
            promotionSubmissionMapper.updateById(submission);

            transaction.setStatus(2);
            transaction.setRejectReason(rejectReason);
            starTransactionMapper.updateById(transaction);

            shopCacheService.evictUserShopCache(submission.getUserId());

            notificationService.notifyUserByTemplate(
                    submission.getUserId(),
                    "shop_promotion_rejected",
                    Map.of(
                            "workUrl", submission.getWorkUrl(),
                            "reason", rejectReason
                    ),
                    "shop_promotion_review_result"
            );
        }
    }

    private IPage<StarTransactionVO> enrichTransactionPage(IPage<StarTransaction> result) {
        Set<Long> userIds = result.getRecords().stream().map(StarTransaction::getUserId).collect(Collectors.toSet());
        Map<Long, String> usernameMap = userIds.isEmpty() ? Map.of() :
                userMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(User::getId, User::getUsername));

        Set<Long> promotionRefIds = result.getRecords().stream()
                .filter(t -> "promotion".equals(t.getRefType()) && t.getRefId() != null)
                .map(StarTransaction::getRefId)
                .collect(Collectors.toSet());
        Map<Long, String> workUrlMap = promotionRefIds.isEmpty() ? Map.of() :
                promotionSubmissionMapper.selectBatchIds(promotionRefIds).stream()
                        .collect(Collectors.toMap(PromotionSubmission::getId, PromotionSubmission::getWorkUrl));

        return result.convert(tx -> toTransactionVO(tx, usernameMap, workUrlMap));
    }

    private StarTransactionVO toTransactionVO(StarTransaction tx, Map<Long, String> usernameMap,
                                               Map<Long, String> workUrlMap) {
        StarTransactionVO vo = new StarTransactionVO();
        vo.setId(tx.getId());
        vo.setUserId(tx.getUserId());
        vo.setUsername(usernameMap.get(tx.getUserId()));
        vo.setTransactionType(tx.getTransactionType());
        vo.setStatus(tx.getStatus());
        vo.setAmount(tx.getAmount());
        vo.setTitle(tx.getTitle());
        vo.setDescription(tx.getDescription());
        vo.setRefType(tx.getRefType());
        vo.setRejectReason(tx.getRejectReason());
        vo.setCreatedAt(tx.getCreatedAt());

        if (tx.getStatus() != null && tx.getStatus() == 0) {
            vo.setAmountDisplay("pending");
        } else if (tx.getStatus() != null && tx.getStatus() == 2) {
            vo.setAmountDisplay("rejected");
        } else if (tx.getTransactionType() != null && tx.getTransactionType() == 1) {
            vo.setAmountDisplay("increase");
        } else if (tx.getTransactionType() != null && tx.getTransactionType() == 2) {
            vo.setAmountDisplay("decrease");
        } else {
            vo.setAmountDisplay("other");
        }

        if ("promotion".equals(tx.getRefType()) && tx.getRefId() != null) {
            vo.setWorkUrl(workUrlMap.get(tx.getRefId()));
        }
        return vo;
    }
}
