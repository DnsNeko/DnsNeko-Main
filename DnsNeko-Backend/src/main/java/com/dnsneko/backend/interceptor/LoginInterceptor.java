package com.dnsneko.backend.interceptor;

import com.dnsneko.backend.entity.Admin;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.AdminMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.service.AdminSessionService;
import com.dnsneko.backend.service.UserSessionService;
import com.dnsneko.backend.util.CookieAuthUtil;
import com.dnsneko.backend.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 登录拦截器
 * 用于校验JWT Token并提取用户信息
 */
@Component
@RequiredArgsConstructor
public class LoginInterceptor implements HandlerInterceptor {

    private static final String ERROR_UNAUTHORIZED = "AUTH_UNAUTHORIZED";
    private static final String ERROR_SESSION_TIMEOUT = "AUTH_SESSION_TIMEOUT";
    private static final String ERROR_TOKEN_EXPIRED = "AUTH_TOKEN_EXPIRED";
    private static final String ERROR_TOKEN_INVALID = "AUTH_TOKEN_INVALID";
    private static final String ERROR_FORBIDDEN_ADMIN = "AUTH_FORBIDDEN_ADMIN";
    private static final String ERROR_FORBIDDEN_USER = "AUTH_FORBIDDEN_USER";
    private static final String ERROR_USER_NOT_FOUND = "AUTH_USER_NOT_FOUND";
    private static final String ERROR_ADMIN_NOT_FOUND = "AUTH_ADMIN_NOT_FOUND";
    private static final String ERROR_ADMIN_DISABLED = "ADMIN_DISABLED";
    private static final String ERROR_USER_FROZEN = "USER_FROZEN";
    private static final String ERROR_USER_BANNED = "USER_BANNED";

    private final JwtUtil jwtUtil;
    private final AdminMapper adminMapper;
    private final UserMapper userMapper;
    private final AdminSessionService adminSessionService;
    private final UserSessionService userSessionService;
    private final CookieAuthUtil cookieAuthUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 放行OPTIONS请求
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String requestURI = request.getRequestURI();
        boolean adminRequest = requestURI.startsWith("/api/admin/");
        String token = adminRequest ? cookieAuthUtil.getAdminToken(request) : cookieAuthUtil.getUserToken(request);
        if (!StringUtils.hasText(token)) {
            String authHeader = request.getHeader("Authorization");
            if (StringUtils.hasText(authHeader) && authHeader.startsWith("Bearer ")) {
                token = authHeader.substring(7);
            }
        }
        if (!StringUtils.hasText(token)) {
            throw BusinessException.of(401, ERROR_UNAUTHORIZED);
        }

        try {
            Claims claims = jwtUtil.parseToken(token);
            if (jwtUtil.isTokenExpired(claims)) {
                throw BusinessException.of(401, ERROR_TOKEN_EXPIRED);
            }

            // 将用户ID存入Request域，方便Controller获取
            Long userId = Long.parseLong(claims.getSubject());
            String username = claims.get("username", String.class);
            String role = claims.get("role", String.class);
            java.util.Date issuedAt = claims.getIssuedAt();
            
            // 权限校验
            if (adminRequest) {
                if (!"admin".equals(role)) {
                    throw BusinessException.of(403, ERROR_FORBIDDEN_ADMIN);
                }
                if (!adminSessionService.isWithinMaxSessionDuration(issuedAt)) {
                    adminSessionService.invalidateSession(token);
                    throw BusinessException.ofKey(401, ERROR_SESSION_TIMEOUT, "AUTH_SESSION_MAX_DURATION_ADMIN");
                }
                if (!adminSessionService.isSessionActive(token, userId)) {
                    throw BusinessException.ofKey(401, ERROR_SESSION_TIMEOUT, "AUTH_SESSION_TIMEOUT_ADMIN");
                }
                validateAdminStatus(userId);
                Long tokenVersion = jwtUtil.getTokenVersionFromClaims(claims);
                if (!tokenVersion.equals(adminSessionService.currentTokenVersion(userId))) {
                    throw BusinessException.ofKey(401, ERROR_TOKEN_INVALID, "AUTH_TOKEN_INVALID_ADMIN");
                }
                adminSessionService.refreshSession(token);
            } else {
                if (!"user".equals(role)) {
                    throw BusinessException.of(403, ERROR_FORBIDDEN_USER);
                }
                if (!userSessionService.isWithinMaxSessionDuration(issuedAt)) {
                    userSessionService.invalidateSession(token);
                    throw BusinessException.ofKey(401, ERROR_SESSION_TIMEOUT, "AUTH_SESSION_MAX_DURATION");
                }
                if (!userSessionService.isSessionActive(token, userId)) {
                    throw BusinessException.of(401, ERROR_SESSION_TIMEOUT);
                }
                validateUserStatus(userId);
                userSessionService.refreshSession(token);
            }
            
            request.setAttribute("userId", userId);
            request.setAttribute("username", username);
            request.setAttribute("role", role);
            
            return true;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw BusinessException.of(401, ERROR_TOKEN_INVALID);
        }
    }

    private void validateUserStatus(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.of(401, ERROR_USER_NOT_FOUND);
        }
        if (Integer.valueOf(1).equals(user.getStatus())) {
            if (StringUtils.hasText(user.getBanReason())) {
                throw BusinessException.ofKey(403, ERROR_USER_FROZEN, "USER_FROZEN_WITH_REASON", user.getBanReason());
            }
            throw BusinessException.of(403, ERROR_USER_FROZEN);
        }
        if (Integer.valueOf(2).equals(user.getStatus())) {
            if (StringUtils.hasText(user.getBanReason())) {
                throw BusinessException.ofKey(403, ERROR_USER_BANNED, "USER_BANNED_WITH_REASON", user.getBanReason());
            }
            throw BusinessException.of(403, ERROR_USER_BANNED);
        }
    }

    private void validateAdminStatus(Long adminId) {
        Admin admin = adminMapper.selectById(adminId);
        if (admin == null) {
            throw BusinessException.of(401, ERROR_ADMIN_NOT_FOUND);
        }
        if (Integer.valueOf(1).equals(admin.getStatus())) {
            throw BusinessException.of(403, ERROR_ADMIN_DISABLED);
        }
    }
}
