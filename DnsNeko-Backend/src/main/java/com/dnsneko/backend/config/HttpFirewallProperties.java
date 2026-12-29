package com.dnsneko.backend.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app.http-firewall")
public class HttpFirewallProperties {

    private boolean allowSemicolon = false;

    private boolean allowUrlEncodedSlash = false;

    private boolean allowUrlEncodedDoubleSlash = false;

    private boolean allowUrlEncodedPeriod = false;

    private boolean allowBackSlash = false;

    private boolean allowNull = false;

    private boolean allowUrlEncodedPercent = false;
}
