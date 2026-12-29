package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.PromotionReviewRequest;
import com.dnsneko.backend.service.ShopService;
import com.dnsneko.backend.vo.PromotionSubmissionVO;
import com.dnsneko.backend.vo.StarTransactionVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 后台商店管理控制器
 */
@RestController
@RequestMapping("/api/admin/shop")
@RequiredArgsConstructor
public class AdminShopController {

    private final ShopService shopService;

    @GetMapping("/promotion/list")
    public Result<IPage<PromotionSubmissionVO>> getPromotionList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String username) {
        return Result.success(shopService.getPromotionSubmissions(page, size, status, username));
    }

    @PostMapping("/promotion/{id}/review")
    public Result<Void> reviewPromotion(
            HttpServletRequest httpRequest,
            @PathVariable Long id,
            @Valid @RequestBody PromotionReviewRequest request) {
        Long adminId = (Long) httpRequest.getAttribute("userId");
        shopService.reviewPromotion(adminId, id, request);
        return Result.success();
    }

    @GetMapping("/transactions")
    public Result<IPage<StarTransactionVO>> getTransactions(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String filterType,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Integer minAmount,
            @RequestParam(required = false) Integer maxAmount) {
        return Result.success(shopService.getAdminTransactions(page, size, filterType, username, minAmount, maxAmount));
    }
}
