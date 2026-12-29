package com.dnsneko.backend.config;

import com.dnsneko.backend.interceptor.LoginInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC配置
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final LoginInterceptor loginInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/api/**") // 拦截所有API请求
                .excludePathPatterns(
                        "/api/auth/login",      // 放行登录
                        "/api/auth/login/**",   // 放行登录相关接口
                        "/api/auth/logout",     // 放行登出清理Cookie
                        "/api/auth/register",   // 放行注册
                        "/api/auth/register/**", // 放行注册相关接口(验证码等)
                        "/api/admin/auth/login", // 放行后台登录
                        "/api/admin/auth/login/**", // 放行后台登录相关接口
                        "/api/admin/auth/logout", // 放行后台登出清理Cookie
                        "/api/domain/roots",    // 放行公开的根域名列表
                        "/api/v1/dns/**",        // 放行DNS API Key接口
                        "/api/public/**",        // 放行公开查询接口
                        "/api/abuse-report/**", // 放行滥用举报公共接口
                        "/api/common/**",        // 放行公共接口
                        "/api/github/binding/callback" // GitHub OAuth 回调
                );
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/api/common/avatars/**")
                .addResourceLocations("classpath:/static/avatars/");
    }
}
