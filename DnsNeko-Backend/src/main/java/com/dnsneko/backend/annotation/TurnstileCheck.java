package com.dnsneko.backend.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Cloudflare Turnstile 人机验证注解
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface TurnstileCheck {
    /**
     * 页面标识，用于匹配配置中的启用页面
     * e.g. "login", "register", "domain_apply", "ticket_create", "ticket_reply", "admin_login"
     */
    String value();
}
