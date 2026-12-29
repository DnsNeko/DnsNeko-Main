package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.annotation.TurnstileCheck;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.PromotionSubmitRequest;
import com.dnsneko.backend.dto.PurchaseDomainQuotaRequest;
import com.dnsneko.backend.dto.PurchaseDomainRenewRequest;
import com.dnsneko.backend.service.ShopService;
import com.dnsneko.backend.vo.InviteRecordPageVO;
import com.dnsneko.backend.vo.ShopOverviewVO;
import com.dnsneko.backend.vo.ShopRenewableDomainVO;
import com.dnsneko.backend.vo.StarTransactionVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户商店控制器
 */
@RestController
@RequestMapping("/api/user/shop")
@RequiredArgsConstructor
public class ShopController {

    private final ShopService shopService;

    @GetMapping("/overview")
    public Result<ShopOverviewVO> getOverview(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(shopService.getOverview(userId));
    }

    @GetMapping("/renewable-domains")
    public Result<List<ShopRenewableDomainVO>> getRenewableDomains(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(shopService.getRenewableDomains(userId));
    }

    @GetMapping("/transactions")
    public Result<IPage<StarTransactionVO>> getTransactions(
            HttpServletRequest httpRequest,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String filterType) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(shopService.getUserTransactions(userId, page, size, filterType));
    }

    @PostMapping("/promotion/submit")
    @TurnstileCheck("shop_promotion_submit")
    public Result<Void> submitPromotion(
            HttpServletRequest httpRequest,
            @Valid @RequestBody PromotionSubmitRequest request) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        shopService.submitPromotion(userId, request);
        return Result.success();
    }

    @PostMapping("/purchase/domain-quota")
    public Result<Void> purchaseDomainQuota(
            HttpServletRequest httpRequest,
            @Valid @RequestBody PurchaseDomainQuotaRequest request) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        shopService.purchaseDomainQuota(userId, request);
        return Result.success();
    }

    @PostMapping("/purchase/domain-renew")
    public Result<Void> purchaseDomainRenew(
            HttpServletRequest httpRequest,
            @Valid @RequestBody PurchaseDomainRenewRequest request) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        shopService.purchaseDomainRenew(userId, request);
        return Result.success();
    }

    @PostMapping("/purchase/self-verification-unlock")
    public Result<Void> purchaseSelfVerificationUnlock(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        shopService.purchaseSelfVerificationUnlock(userId);
        return Result.success();
    }

    @GetMapping("/invite/records")
    public Result<InviteRecordPageVO> getInviteRecords(
            HttpServletRequest httpRequest,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(shopService.getInviteRecords(userId, page, size));
    }
}
