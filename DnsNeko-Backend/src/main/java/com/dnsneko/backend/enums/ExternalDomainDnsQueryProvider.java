package com.dnsneko.backend.enums;

import lombok.Getter;
import org.springframework.util.StringUtils;

@Getter
public enum ExternalDomainDnsQueryProvider {
    LOCAL("local", "本地查询", null),
    ALI_DOH("ali_doh", "阿里 DoH", "https://223.5.5.5/dns-query"),
    CLOUDFLARE_DOH("cloudflare_doh", "Cloudflare DoH", "https://1.1.1.1/dns-query"),
    GOOGLE_DOH("google_doh", "Google DoH", "https://8.8.8.8/dns-query"),
    NONE("none", "不使用", null);

    private final String code;
    private final String label;
    private final String dohEndpoint;

    ExternalDomainDnsQueryProvider(String code, String label, String dohEndpoint) {
        this.code = code;
        this.label = label;
        this.dohEndpoint = dohEndpoint;
    }

    public boolean isEnabled() {
        return this != NONE;
    }

    public static ExternalDomainDnsQueryProvider fromConfig(String value, ExternalDomainDnsQueryProvider defaultValue) {
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        String normalized = value.trim().toLowerCase();
        for (ExternalDomainDnsQueryProvider provider : values()) {
            if (provider.code.equals(normalized)) {
                return provider;
            }
        }
        return defaultValue;
    }
}
