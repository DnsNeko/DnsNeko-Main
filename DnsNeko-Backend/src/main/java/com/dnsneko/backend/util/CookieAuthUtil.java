package com.dnsneko.backend.util;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class CookieAuthUtil {

    public static final String USER_TOKEN_COOKIE = "DNSNEKO_USER_TOKEN";
    public static final String ADMIN_TOKEN_COOKIE = "DNSNEKO_ADMIN_TOKEN";

    private final boolean secureCookie;
    private final String sameSite;

    public CookieAuthUtil(
            @Value("${auth.cookie.secure:false}") boolean secureCookie,
            @Value("${auth.cookie.same-site:Lax}") String sameSite
    ) {
        this.secureCookie = secureCookie;
        this.sameSite = StringUtils.hasText(sameSite) ? sameSite.trim() : "Lax";
    }

    public void addUserToken(HttpServletResponse response, String token, long maxAgeSeconds) {
        addTokenCookie(response, USER_TOKEN_COOKIE, token, maxAgeSeconds);
    }

    public void addAdminToken(HttpServletResponse response, String token, long maxAgeSeconds) {
        addTokenCookie(response, ADMIN_TOKEN_COOKIE, token, maxAgeSeconds);
    }

    public void clearUserToken(HttpServletResponse response) {
        addTokenCookie(response, USER_TOKEN_COOKIE, "", 0);
    }

    public void clearAdminToken(HttpServletResponse response) {
        addTokenCookie(response, ADMIN_TOKEN_COOKIE, "", 0);
    }

    public String getUserToken(HttpServletRequest request) {
        return getCookieValue(request, USER_TOKEN_COOKIE);
    }

    public String getAdminToken(HttpServletRequest request) {
        return getCookieValue(request, ADMIN_TOKEN_COOKIE);
    }

    private void addTokenCookie(HttpServletResponse response, String name, String value, long maxAgeSeconds) {
        StringBuilder header = new StringBuilder();
        header.append(name).append('=').append(value == null ? "" : value)
                .append("; Path=/")
                .append("; Max-Age=").append(Math.max(0, maxAgeSeconds))
                .append("; HttpOnly")
                .append("; SameSite=").append(sameSite);
        if (secureCookie) {
            header.append("; Secure");
        }
        response.addHeader("Set-Cookie", header.toString());
    }

    private String getCookieValue(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName()) && StringUtils.hasText(cookie.getValue())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
