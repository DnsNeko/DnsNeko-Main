package com.dnsneko.backend.config;

import com.dnsneko.backend.filter.HttpFirewallFilter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.security.web.firewall.HttpFirewall;
import org.springframework.security.web.firewall.StrictHttpFirewall;

@Configuration
@EnableConfigurationProperties(HttpFirewallProperties.class)
public class HttpFirewallConfig {

    @Bean
    public HttpFirewall httpFirewall(HttpFirewallProperties properties) {
        StrictHttpFirewall firewall = new StrictHttpFirewall();
        firewall.setAllowSemicolon(properties.isAllowSemicolon());
        firewall.setAllowUrlEncodedSlash(properties.isAllowUrlEncodedSlash());
        firewall.setAllowUrlEncodedDoubleSlash(properties.isAllowUrlEncodedDoubleSlash());
        firewall.setAllowUrlEncodedPeriod(properties.isAllowUrlEncodedPeriod());
        firewall.setAllowBackSlash(properties.isAllowBackSlash());
        firewall.setAllowNull(properties.isAllowNull());
        firewall.setAllowUrlEncodedPercent(properties.isAllowUrlEncodedPercent());
        return firewall;
    }

    @Bean
    public FilterRegistrationBean<HttpFirewallFilter> httpFirewallFilterRegistration(HttpFirewallFilter httpFirewallFilter) {
        FilterRegistrationBean<HttpFirewallFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(httpFirewallFilter);
        registration.addUrlPatterns("/*");
        registration.setName("httpFirewallFilter");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }
}
