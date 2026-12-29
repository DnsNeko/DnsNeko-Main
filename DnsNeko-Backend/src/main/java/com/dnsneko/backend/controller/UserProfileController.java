package com.dnsneko.backend.controller;

import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.annotation.AccountRateLimit;
import com.dnsneko.backend.dto.ChangePasswordRequest;
import com.dnsneko.backend.dto.ChangeEmailRequest;
import com.dnsneko.backend.dto.NewEmailCodeRequest;
import com.dnsneko.backend.dto.TwoFactorDisableRequest;
import com.dnsneko.backend.dto.TwoFactorEnableRequest;
import com.dnsneko.backend.dto.UpdateProfileRequest;
import com.dnsneko.backend.dto.UpdateWhoisContactRequest;
import com.dnsneko.backend.service.UserProfileService;
import com.dnsneko.backend.util.IpUtil;
import com.dnsneko.backend.vo.EmailChangeStatusVO;
import com.dnsneko.backend.vo.TwoFactorSetupVO;
import com.dnsneko.backend.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.web.bind.annotation.*;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.entity.LoginLog;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 用户个人中心控制器
 */
@RestController
@RequestMapping("/api/user/profile")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserProfileService userProfileService;
    private final com.dnsneko.backend.service.LoginLogService loginLogService;

    /**
     * 获取用户完整资料
     */
    @GetMapping
    public Result<UserVO> getUserProfile(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(userProfileService.getUserProfile(userId));
    }

    /**
     * 获取登录日志
     */
    @GetMapping("/logs")
    public Result<IPage<LoginLog>> getLoginLogs(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(loginLogService.getUserLoginLogs(userId, page, size));
    }

    /**
     * 更新个人资料
     */
    @PutMapping
    @AccountRateLimit(key = "user-profile:update", limit = 2, windowSeconds = 60, errorCode = "RATE_PROFILE_UPDATE", message = "个人资料修改过于频繁，请一分钟后重试")
    public Result<Void> updateProfile(@RequestBody UpdateProfileRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        userProfileService.updateProfile(userId, request);
        return Result.success();
    }

    /**
     * 更新 Whois 域名联系人
     */
    @PutMapping("/whois-contact")
    @AccountRateLimit(key = "user-profile:whois-contact", limit = 2, windowSeconds = 60, errorCode = "RATE_WHOIS_CONTACT", message = "联系人资料修改过于频繁，请一分钟后重试")
    public Result<Void> updateWhoisContact(@RequestBody UpdateWhoisContactRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        userProfileService.updateWhoisContact(userId, request);
        return Result.success();
    }

    /**
     * 修改密码
     */
    @PostMapping("/password/code")
    public Result<Void> sendChangePasswordCode(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        String clientIp = IpUtil.getClientIp(httpRequest);
        userProfileService.sendChangePasswordCode(userId, clientIp);
        return Result.success();
    }

    @PostMapping("/password")
    public Result<Void> changePassword(@RequestBody @Valid ChangePasswordRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        userProfileService.changePassword(userId, request);
        return Result.success();
    }

    /**
     * 获取可选头像列表
     */
    @GetMapping("/avatars")
    public Result<List<String>> getAvatars() {
        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources("classpath:/static/avatars/*.webp");
            List<String> avatars = Stream.of(resources)
                    .map(Resource::getFilename)
                    .filter(name -> name != null && !name.isBlank())
                    .sorted()
                    .collect(Collectors.toList());
            return Result.success(avatars);
        } catch (Exception e) {
            return Result.success(new ArrayList<>());
        }
    }

    @GetMapping("/email-change/status")
    public Result<EmailChangeStatusVO> getEmailChangeStatus(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(userProfileService.getEmailChangeStatus(userId));
    }

    @PostMapping("/email-change/current/code")
    public Result<Void> sendCurrentEmailChangeCode(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        String clientIp = IpUtil.getClientIp(httpRequest);
        userProfileService.sendCurrentEmailChangeCode(userId, clientIp);
        return Result.success();
    }

    @PostMapping("/email-change/new/code")
    public Result<Void> sendNewEmailChangeCode(@RequestBody @Valid NewEmailCodeRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        String clientIp = IpUtil.getClientIp(httpRequest);
        userProfileService.sendNewEmailChangeCode(userId, request.getNewEmail(), clientIp);
        return Result.success();
    }

    @PostMapping("/email-change")
    public Result<Void> changeEmail(@RequestBody @Valid ChangeEmailRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        userProfileService.changeEmail(userId, request);
        return Result.success();
    }

    @PostMapping("/2fa/setup")
    public Result<TwoFactorSetupVO> setupTwoFactor(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(userProfileService.setupTwoFactor(userId));
    }

    @PostMapping("/2fa/enable")
    public Result<Void> enableTwoFactor(@RequestBody @Valid TwoFactorEnableRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        userProfileService.enableTwoFactor(userId, request);
        return Result.success();
    }

    @PostMapping("/2fa/disable/code")
    public Result<Void> sendDisableTwoFactorCode(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        String clientIp = IpUtil.getClientIp(httpRequest);
        userProfileService.sendDisableTwoFactorCode(userId, clientIp);
        return Result.success();
    }

    @PostMapping("/2fa/disable")
    public Result<Void> disableTwoFactor(@RequestBody @Valid TwoFactorDisableRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        userProfileService.disableTwoFactor(userId, request);
        return Result.success();
    }
}
