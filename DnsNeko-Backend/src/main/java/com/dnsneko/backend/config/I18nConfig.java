package com.dnsneko.backend.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 后端响应文案多语言配置。
 * 根据请求头 Accept-Language（与前端页面语言一致）解析文案。
 */
@Configuration
public class I18nConfig {

    public static final Locale DEFAULT_LOCALE = Locale.forLanguageTag("zh-CN");

    public static final List<Locale> SUPPORTED_LOCALES = List.of(
            Locale.forLanguageTag("zh-CN"),
            Locale.forLanguageTag("en-US"),
            Locale.forLanguageTag("ja-JP"),
            Locale.forLanguageTag("ko-KR"),
            Locale.forLanguageTag("ru-RU")
    );

    private static final Map<String, Locale> LANGUAGE_ALIASES = Map.ofEntries(
            Map.entry("zh", Locale.forLanguageTag("zh-CN")),
            Map.entry("zh-cn", Locale.forLanguageTag("zh-CN")),
            Map.entry("zh_cn", Locale.forLanguageTag("zh-CN")),
            Map.entry("en", Locale.forLanguageTag("en-US")),
            Map.entry("en-us", Locale.forLanguageTag("en-US")),
            Map.entry("en_us", Locale.forLanguageTag("en-US")),
            Map.entry("ja", Locale.forLanguageTag("ja-JP")),
            Map.entry("ja-jp", Locale.forLanguageTag("ja-JP")),
            Map.entry("ja_jp", Locale.forLanguageTag("ja-JP")),
            Map.entry("ko", Locale.forLanguageTag("ko-KR")),
            Map.entry("ko-kr", Locale.forLanguageTag("ko-KR")),
            Map.entry("ko_kr", Locale.forLanguageTag("ko-KR")),
            Map.entry("ru", Locale.forLanguageTag("ru-RU")),
            Map.entry("ru-ru", Locale.forLanguageTag("ru-RU")),
            Map.entry("ru_ru", Locale.forLanguageTag("ru-RU"))
    );

    @Bean
    public MessageSource messageSource() {
        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasename("classpath:i18n/messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        messageSource.setDefaultLocale(DEFAULT_LOCALE);
        messageSource.setCacheSeconds(3600);
        return messageSource;
    }

    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver() {
            @Override
            public Locale resolveLocale(HttpServletRequest request) {
                String header = request.getHeader("Accept-Language");
                if (!StringUtils.hasText(header)) {
                    return DEFAULT_LOCALE;
                }
                // 优先取前端直接发送的完整语言标签（如 zh-CN），再回退到浏览器协商列表
                String primary = header.split(",")[0].trim();
                Locale matched = matchLocale(primary);
                if (matched != null) {
                    return matched;
                }
                List<Locale.LanguageRange> ranges = Locale.LanguageRange.parse(header);
                Locale best = Locale.lookup(ranges, SUPPORTED_LOCALES);
                return best != null ? best : DEFAULT_LOCALE;
            }
        };
        resolver.setDefaultLocale(DEFAULT_LOCALE);
        resolver.setSupportedLocales(SUPPORTED_LOCALES);
        return resolver;
    }

    /**
     * 将前端语言码或 Accept-Language 片段归一化为受支持的 Locale。
     */
    public static Locale matchLocale(String languageTag) {
        if (!StringUtils.hasText(languageTag)) {
            return DEFAULT_LOCALE;
        }
        String normalized = languageTag.trim().replace('_', '-');
        String lower = normalized.toLowerCase(Locale.ROOT);
        Locale alias = LANGUAGE_ALIASES.get(lower);
        if (alias != null) {
            return alias;
        }
        Locale parsed = Locale.forLanguageTag(normalized);
        for (Locale supported : SUPPORTED_LOCALES) {
            if (supported.equals(parsed)
                    || supported.getLanguage().equalsIgnoreCase(parsed.getLanguage())
                    && supported.getCountry().equalsIgnoreCase(parsed.getCountry())) {
                return supported;
            }
        }
        for (Locale supported : SUPPORTED_LOCALES) {
            if (supported.getLanguage().equalsIgnoreCase(parsed.getLanguage())) {
                return supported;
            }
        }
        return null;
    }

    public static Locale toSupportedLocale(String languageTag) {
        Locale matched = matchLocale(languageTag);
        return matched != null ? matched : DEFAULT_LOCALE;
    }
}
