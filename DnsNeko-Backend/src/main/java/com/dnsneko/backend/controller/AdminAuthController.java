package com.dnsneko.backend.controller;

import com.dnsneko.backend.annotation.TurnstileCheck;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.LoginEmailCodeRequest;
import com.dnsneko.backend.dto.LoginRequest;
import com.dnsneko.backend.service.AdminAuthService;
import com.dnsneko.backend.util.CookieAuthUtil;
import com.dnsneko.backend.util.IpUtil;
import com.dnsneko.backend.vo.LoginResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员认证控制器
 */
@RestController
@RequestMapping("/api/admin/auth")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminAuthService adminAuthService;
    private final CookieAuthUtil cookieAuthUtil;

    @PostMapping("/login/email-code")
    @TurnstileCheck("admin_login")
    public Result<Void> sendLoginEmailCode(@Valid @RequestBody LoginEmailCodeRequest request, HttpServletRequest httpRequest) {
        String clientIp = IpUtil.getClientIp(httpRequest);
        String userAgent = httpRequest.getHeader("User-Agent");
        adminAuthService.sendLoginEmailCode(request, clientIp, userAgent);
        return Result.success();
    }

    @PostMapping("/login")
    @TurnstileCheck("admin_login")
    public Result<LoginResponse> login(@RequestBody @Valid LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String clientIp = IpUtil.getClientIp(httpRequest);
        String userAgent = httpRequest.getHeader("User-Agent");
        LoginResponse response = adminAuthService.login(request, clientIp, userAgent);
        cookieAuthUtil.addAdminToken(httpResponse, response.getToken(), 3600);
        response.setToken(null);
        return Result.success(response);
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        adminAuthService.logout(cookieAuthUtil.getAdminToken(httpRequest));
        cookieAuthUtil.clearAdminToken(httpResponse);
        return Result.success();
    }
}
