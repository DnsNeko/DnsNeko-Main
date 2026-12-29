package com.dnsneko.backend.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 按账号限流注解
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AccountRateLimit {

    String key();

    int limit();

    int windowSeconds();

    String message() default "请求过于频繁，请稍后再试";

    String errorCode() default "ACCOUNT_RATE_LIMITED";
}
