package com.dnsneko.backend.util;

import com.dnsneko.backend.config.I18nConfig;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Locale;

/**
 * 后端多语言文案工具。优先按 messageKey 从 MessageSource 解析，找不到则回退原文。
 */
@Component
@RequiredArgsConstructor
public class I18nUtil {

    private final MessageSource messageSource;

    private static I18nUtil instance;

    @PostConstruct
    void init() {
        instance = this;
    }

    public static String get(String code, Object... args) {
        if (instance == null) {
            return code;
        }
        return instance.resolve(code, null, LocaleContextHolder.getLocale(), args);
    }

    public static String getOrDefault(String code, String defaultMessage, Object... args) {
        if (instance == null) {
            return defaultMessage != null ? defaultMessage : code;
        }
        return instance.resolve(code, defaultMessage, LocaleContextHolder.getLocale(), args);
    }

    public static String get(Locale locale, String code, Object... args) {
        if (instance == null) {
            return code;
        }
        Locale target = locale != null ? locale : I18nConfig.DEFAULT_LOCALE;
        return instance.resolve(code, null, target, args);
    }

    public static String getOrDefault(Locale locale, String code, String defaultMessage, Object... args) {
        if (instance == null) {
            return defaultMessage != null ? defaultMessage : code;
        }
        Locale target = locale != null ? locale : I18nConfig.DEFAULT_LOCALE;
        return instance.resolve(code, defaultMessage, target, args);
    }

    /**
     * 解析业务异常文案：messageKey → errorCode → fallbackMessage。
     * 若文案含占位符但未提供 args，则回退到 fallbackMessage（兼容尚未迁移的拼接中文）。
     */
    public static String resolveExceptionMessage(String messageKey, String errorCode, String fallbackMessage, Object[] args) {
        if (instance == null) {
            return StringUtils.hasText(fallbackMessage) ? fallbackMessage
                    : (StringUtils.hasText(errorCode) ? errorCode : "error");
        }
        Locale locale = LocaleContextHolder.getLocale();
        Object[] safeArgs = args != null ? args : new Object[0];
        if (StringUtils.hasText(messageKey)) {
            String resolved = instance.tryResolve(messageKey, safeArgs, locale);
            if (isUsableResolvedMessage(resolved, safeArgs)) {
                return resolved;
            }
        }
        if (StringUtils.hasText(errorCode) && !errorCode.equals(messageKey)) {
            String resolved = instance.tryResolve(errorCode, safeArgs, locale);
            if (isUsableResolvedMessage(resolved, safeArgs)) {
                return resolved;
            }
        }
        if (StringUtils.hasText(fallbackMessage)) {
            String resolved = instance.tryResolve(fallbackMessage, safeArgs, locale);
            if (isUsableResolvedMessage(resolved, safeArgs)) {
                return resolved;
            }
            return fallbackMessage;
        }
        return instance.resolve("error.system", "系统异常，请稍后重试", locale);
    }

    private static boolean isUsableResolvedMessage(String resolved, Object[] args) {
        if (!StringUtils.hasText(resolved)) {
            return false;
        }
        if (args != null && args.length > 0) {
            return true;
        }
        // 无参数时若仍含 {0}/{1}，说明该键需要占位参数，应回退原文
        return !resolved.contains("{0}") && !resolved.contains("{1}");
    }

    private String resolve(String code, String defaultMessage, Locale locale, Object... args) {
        if (!StringUtils.hasText(code)) {
            return defaultMessage != null ? defaultMessage : "";
        }
        Object[] safeArgs = args != null ? args : new Object[0];
        try {
            return messageSource.getMessage(code, safeArgs, locale);
        } catch (NoSuchMessageException e) {
            if (defaultMessage != null) {
                return defaultMessage;
            }
            return code;
        }
    }

    private String tryResolve(String code, Object[] args, Locale locale) {
        try {
            return messageSource.getMessage(code, args, locale);
        } catch (NoSuchMessageException e) {
            return null;
        }
    }
}
