package com.dnsneko.backend.controller;

import com.dnsneko.backend.annotation.TurnstileCheck;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.LoginEmailCodeRequest;
import com.dnsneko.backend.dto.LoginRequest;
import com.dnsneko.backend.dto.RegisterEmailCodeRequest;
import com.dnsneko.backend.dto.RegisterRequest;
import com.dnsneko.backend.dto.VerifyRegisterEmailCodeRequest;
import com.dnsneko.backend.service.AuthService;
import com.dnsneko.backend.service.TurnstileService;
import com.dnsneko.backend.util.CookieAuthUtil;
import com.dnsneko.backend.util.IpUtil;
import com.dnsneko.backend.vo.LoginResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

/**
 * 认证控制器
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    
    private final AuthService authService;
    private final CookieAuthUtil cookieAuthUtil;
    private final TurnstileService turnstileService;
    
    /**
     * 用户注册
     */
    @PostMapping("/register")
    @TurnstileCheck("register")
    public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String clientIp = IpUtil.getClientIp(httpRequest);
        String userAgent = httpRequest.getHeader("User-Agent");
        LoginResponse response = authService.register(request, clientIp, userAgent);
        cookieAuthUtil.addUserToken(httpResponse, response.getToken(), 604800);
        response.setToken(null);
        return Result.success(response);
    }

    @PostMapping("/register/email-code")
    @TurnstileCheck("register")
    public Result<Void> sendRegisterEmailCode(@Valid @RequestBody RegisterEmailCodeRequest request, HttpServletRequest httpRequest) {
        String clientIp = IpUtil.getClientIp(httpRequest);
        authService.sendRegisterEmailCode(request.getUsername(), request.getEmail(), clientIp);
        return Result.success();
    }

    /**
     * 注册第一步校验邮箱验证码，通过后才允许提交注册。不消耗验证码，注册接口仍会再次校验。
     */
    @PostMapping("/register/verify-email-code")
    @TurnstileCheck("register")
    public Result<Void> verifyRegisterEmailCode(@Valid @RequestBody VerifyRegisterEmailCodeRequest request, HttpServletRequest httpRequest) {
        String clientIp = IpUtil.getClientIp(httpRequest);
        authService.verifyRegisterEmailCode(request.getUsername(), request.getEmail(), request.getEmailCode());
        turnstileService.markValidationPassed("register", clientIp);
        return Result.success();
    }

    @PostMapping("/login/email-code")
    @TurnstileCheck("login")
    public Result<Void> sendLoginEmailCode(@Valid @RequestBody LoginEmailCodeRequest request, HttpServletRequest httpRequest) {
        String clientIp = IpUtil.getClientIp(httpRequest);
        String userAgent = httpRequest.getHeader("User-Agent");
        authService.sendLoginEmailCode(request, clientIp, userAgent);
        return Result.success();
    }
    
    /**
     * 用户登录
     */
    @PostMapping("/login")
    @TurnstileCheck("login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String clientIp = IpUtil.getClientIp(httpRequest);
        String userAgent = httpRequest.getHeader("User-Agent");
        LoginResponse response = authService.login(request, clientIp, userAgent);
        cookieAuthUtil.addUserToken(httpResponse, response.getToken(), 604800);
        response.setToken(null);
        return Result.success(response);
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String token = cookieAuthUtil.getUserToken(httpRequest);
        if (!StringUtils.hasText(token)) {
            String authHeader = httpRequest.getHeader("Authorization");
            if (StringUtils.hasText(authHeader) && authHeader.startsWith("Bearer ")) {
                token = authHeader.substring(7);
            }
        }
        if (StringUtils.hasText(token)) {
            authService.logout(token);
        }
        cookieAuthUtil.clearUserToken(httpResponse);
        return Result.success();
    }
}
