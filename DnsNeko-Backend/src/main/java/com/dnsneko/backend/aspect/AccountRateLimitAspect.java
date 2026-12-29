package com.dnsneko.backend.aspect;

import com.dnsneko.backend.annotation.AccountRateLimit;
import com.dnsneko.backend.service.SecurityThrottleService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
@RequiredArgsConstructor
public class AccountRateLimitAspect {

    private final SecurityThrottleService securityThrottleService;

    @Around("@annotation(accountRateLimit)")
    public Object around(ProceedingJoinPoint joinPoint, AccountRateLimit accountRateLimit) throws Throwable {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        Long userId = (Long) request.getAttribute("userId");
        securityThrottleService.ensureAccountActionAllowed(
                userId,
                accountRateLimit.key(),
                accountRateLimit.limit(),
                accountRateLimit.windowSeconds(),
                accountRateLimit.errorCode(),
                accountRateLimit.message()
        );
        return joinPoint.proceed();
    }
}
