package com.dnsneko.backend.controller;

import com.dnsneko.backend.annotation.AccountRateLimit;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.SelfServiceVerificationCreateRequest;
import com.dnsneko.backend.dto.SelfServiceVerificationValidateRequest;
import com.dnsneko.backend.service.SelfServiceVerificationService;
import com.dnsneko.backend.vo.SelfServiceVerificationFlowVO;
import com.dnsneko.backend.vo.SelfServiceVerificationStatusVO;
import com.dnsneko.backend.vo.SelfServiceVerificationValidationVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/self-service-verification")
@RequiredArgsConstructor
public class SelfServiceVerificationController {

    private final SelfServiceVerificationService selfServiceVerificationService;

    @GetMapping("/status")
    public Result<SelfServiceVerificationStatusVO> status(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(selfServiceVerificationService.getStatus(userId));
    }

    @GetMapping("/domains")
    public Result<List<SelfServiceVerificationFlowVO>> normalDomains(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(selfServiceVerificationService.normalDomains(userId));
    }

    @PostMapping("/validate")
    @AccountRateLimit(key = "self-service-verification:validate", limit = 3, windowSeconds = 60, errorCode = "RATE_SELF_SERVICE_VALIDATE", message = "验证请求过于频繁，请稍后再试")
    public Result<SelfServiceVerificationValidationVO> validate(@RequestBody @Valid SelfServiceVerificationValidateRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(selfServiceVerificationService.validate(request, userId));
    }

    @PostMapping("/create")
    @AccountRateLimit(key = "self-service-verification:create", limit = 2, windowSeconds = 180, errorCode = "RATE_SELF_SERVICE_CREATE", message = "创建流程过于频繁，请稍后再试")
    public Result<SelfServiceVerificationFlowVO> create(@RequestBody @Valid SelfServiceVerificationCreateRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(selfServiceVerificationService.create(request, userId));
    }

    @GetMapping("/current")
    public Result<SelfServiceVerificationFlowVO> current(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(selfServiceVerificationService.current(userId));
    }

    @GetMapping("/flow/{flowId}")
    public Result<SelfServiceVerificationFlowVO> flow(@PathVariable String flowId, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(selfServiceVerificationService.getFlow(flowId, userId));
    }

    @PostMapping("/flow/{flowId}/cancel")
    public Result<Void> cancel(@PathVariable String flowId, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        selfServiceVerificationService.cancel(flowId, userId);
        return Result.success();
    }
}
