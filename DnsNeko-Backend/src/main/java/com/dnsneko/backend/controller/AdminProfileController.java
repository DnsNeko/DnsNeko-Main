package com.dnsneko.backend.controller;

import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.AdminChangeEmailRequest;
import com.dnsneko.backend.dto.AdminChangePasswordRequest;
import com.dnsneko.backend.dto.NewEmailCodeRequest;
import com.dnsneko.backend.dto.TwoFactorDisableRequest;
import com.dnsneko.backend.dto.TwoFactorEnableRequest;
import com.dnsneko.backend.service.AdminProfileService;
import com.dnsneko.backend.util.IpUtil;
import com.dnsneko.backend.vo.AdminProfileVO;
import com.dnsneko.backend.vo.TwoFactorSetupVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/profile")
@RequiredArgsConstructor
public class AdminProfileController {

    private final AdminProfileService adminProfileService;

    @GetMapping
    public Result<AdminProfileVO> getProfile(HttpServletRequest request) {
        Long adminId = (Long) request.getAttribute("userId");
        return Result.success(adminProfileService.getProfile(adminId));
    }

    @PatchMapping("/username")
    public Result<Void> changeUsername(@RequestBody Map<String, String> request, HttpServletRequest httpRequest) {
        Long adminId = (Long) httpRequest.getAttribute("userId");
        adminProfileService.changeUsername(adminId, request.get("username"));
        return Result.success();
    }

    @PostMapping("/password/code")
    public Result<Void> sendChangePasswordCode(HttpServletRequest request) {
        Long adminId = (Long) request.getAttribute("userId");
        String clientIp = IpUtil.getClientIp(request);
        adminProfileService.sendChangePasswordCode(adminId, clientIp);
        return Result.success();
    }

    @PostMapping("/password")
    public Result<Void> changePassword(@RequestBody @Valid AdminChangePasswordRequest request, HttpServletRequest httpRequest) {
        Long adminId = (Long) httpRequest.getAttribute("userId");
        adminProfileService.changePassword(adminId, request);
        return Result.success();
    }

    @PostMapping("/email-change/current/code")
    public Result<Void> sendCurrentEmailChangeCode(HttpServletRequest request) {
        Long adminId = (Long) request.getAttribute("userId");
        String clientIp = IpUtil.getClientIp(request);
        adminProfileService.sendCurrentEmailChangeCode(adminId, clientIp);
        return Result.success();
    }

    @PostMapping("/email-change/new/code")
    public Result<Void> sendNewEmailChangeCode(@RequestBody @Valid NewEmailCodeRequest request, HttpServletRequest httpRequest) {
        Long adminId = (Long) httpRequest.getAttribute("userId");
        String clientIp = IpUtil.getClientIp(httpRequest);
        adminProfileService.sendNewEmailChangeCode(adminId, request.getNewEmail(), clientIp);
        return Result.success();
    }

    @PostMapping("/email-change")
    public Result<Void> changeEmail(@RequestBody @Valid AdminChangeEmailRequest request, HttpServletRequest httpRequest) {
        Long adminId = (Long) httpRequest.getAttribute("userId");
        adminProfileService.changeEmail(adminId, request);
        return Result.success();
    }

    @PostMapping("/2fa/setup")
    public Result<TwoFactorSetupVO> setupTwoFactor(HttpServletRequest request) {
        Long adminId = (Long) request.getAttribute("userId");
        return Result.success(adminProfileService.setupTwoFactor(adminId));
    }

    @PostMapping("/2fa/enable")
    public Result<Void> enableTwoFactor(@RequestBody @Valid TwoFactorEnableRequest request, HttpServletRequest httpRequest) {
        Long adminId = (Long) httpRequest.getAttribute("userId");
        adminProfileService.enableTwoFactor(adminId, request);
        return Result.success();
    }

    @PostMapping("/2fa/disable/code")
    public Result<Void> sendDisableTwoFactorCode(HttpServletRequest request) {
        Long adminId = (Long) request.getAttribute("userId");
        String clientIp = IpUtil.getClientIp(request);
        adminProfileService.sendDisableTwoFactorCode(adminId, clientIp);
        return Result.success();
    }

    @PostMapping("/2fa/disable")
    public Result<Void> disableTwoFactor(@RequestBody @Valid TwoFactorDisableRequest request, HttpServletRequest httpRequest) {
        Long adminId = (Long) httpRequest.getAttribute("userId");
        adminProfileService.disableTwoFactor(adminId, request);
        return Result.success();
    }
}
