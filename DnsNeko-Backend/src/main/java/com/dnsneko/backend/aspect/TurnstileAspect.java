package com.dnsneko.backend.aspect;

import com.dnsneko.backend.annotation.TurnstileCheck;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.service.TurnstileService;
import com.dnsneko.backend.util.IpUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Turnstile 验证切面
 */
@Aspect
@Component
@RequiredArgsConstructor
public class TurnstileAspect {

    private final TurnstileService turnstileService;

    @Pointcut("@annotation(com.dnsneko.backend.annotation.TurnstileCheck)")
    public void turnstileCheckPointcut() {}

    @Around("turnstileCheckPointcut() && @annotation(turnstileCheck)")
    public Object checkTurnstile(ProceedingJoinPoint joinPoint, TurnstileCheck turnstileCheck) throws Throwable {
        String pageIdentifier = turnstileCheck.value();

        // 检查是否需要验证
        if (turnstileService.isValidationRequired(pageIdentifier)) {
            HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
            String clientIp = IpUtil.getClientIp(request);

            if (turnstileService.canReuseRecentValidation(pageIdentifier, clientIp)) {
                return joinPoint.proceed();
            }
            
            // 从 Header 获取 Token
            String token = request.getHeader("X-Turnstile-Token");
            
            if (!StringUtils.hasText(token)) {
                return Result.error(400, "请完成人机验证");
            }

            boolean isValid = turnstileService.verifyToken(token, clientIp);
            
            if (!isValid) {
                return Result.error(400, "人机验证失败，请重试");
            }

            turnstileService.markValidationPassed(pageIdentifier, clientIp);
        }

        return joinPoint.proceed();
    }
}
