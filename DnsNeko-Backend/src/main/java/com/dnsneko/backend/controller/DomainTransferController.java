package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.annotation.AccountRateLimit;
import com.dnsneko.backend.annotation.TurnstileCheck;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.DomainTransferActionRequest;
import com.dnsneko.backend.dto.DomainTransferCreateRequest;
import com.dnsneko.backend.dto.DomainTransferTargetRequest;
import com.dnsneko.backend.service.DomainTransferService;
import com.dnsneko.backend.util.IpUtil;
import com.dnsneko.backend.vo.DomainTransferListVO;
import com.dnsneko.backend.vo.DomainTransferTargetVO;
import com.dnsneko.backend.vo.DomainTransferVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/domain/transfer")
@RequiredArgsConstructor
public class DomainTransferController {

    private final DomainTransferService domainTransferService;

    @GetMapping("/domains")
    public Result<List<Map<String, Object>>> getTransferableDomains(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(domainTransferService.getTransferableDomains(userId));
    }

    @PostMapping("/target")
    @AccountRateLimit(key = "domain:transfer:target", limit = 10, windowSeconds = 60, errorCode = "RATE_TRANSFER_TARGET", message = "请求过于频繁，请稍后再试")
    public Result<DomainTransferTargetVO> findTarget(@RequestBody @Valid DomainTransferTargetRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(domainTransferService.findTargetUser(request.getKeyword(), userId));
    }

    @PostMapping("/code")
    public Result<Void> sendTransferCode(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        domainTransferService.sendTransferVerifyCode(userId, IpUtil.getClientIp(httpRequest));
        return Result.success();
    }

    @PostMapping("/create")
    @AccountRateLimit(key = "domain:transfer:create", limit = 5, windowSeconds = 1800, errorCode = "RATE_TRANSFER_CREATE", message = "域名转移提交过于频繁，请稍后再试")
    @TurnstileCheck("domain_transfer_apply")
    public Result<Long> createTransfer(@RequestBody @Valid DomainTransferCreateRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(domainTransferService.createTransfer(userId, request));
    }

    @GetMapping("/out/list")
    public Result<IPage<DomainTransferListVO>> getTransferOutList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status,
            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(domainTransferService.getTransferOutList(userId, page, size, status));
    }

    @GetMapping("/in/list")
    public Result<IPage<DomainTransferListVO>> getTransferInList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status,
            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(domainTransferService.getTransferInList(userId, page, size, status));
    }

    @GetMapping("/out/{id}")
    public Result<DomainTransferVO> getTransferOutDetail(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(domainTransferService.getTransferDetail(userId, id, true));
    }

    @GetMapping("/in/{id}")
    public Result<DomainTransferVO> getTransferInDetail(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(domainTransferService.getTransferDetail(userId, id, false));
    }

    @PostMapping("/out/{id}/cancel")
    public Result<Void> cancelTransfer(@PathVariable Long id, @RequestBody(required = false) DomainTransferActionRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        domainTransferService.cancelTransfer(userId, id, request == null ? null : request.getReason());
        return Result.success();
    }

    @PostMapping("/in/{id}/reject")
    public Result<Void> rejectTransfer(@PathVariable Long id, @RequestBody(required = false) DomainTransferActionRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        domainTransferService.rejectTransfer(userId, id, request == null ? null : request.getReason());
        return Result.success();
    }

    @PostMapping("/in/{id}/accept")
    public Result<Void> acceptTransfer(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        domainTransferService.acceptTransfer(userId, id);
        return Result.success();
    }
}
