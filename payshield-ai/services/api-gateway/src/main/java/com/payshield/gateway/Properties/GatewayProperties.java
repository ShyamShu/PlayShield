
package com.payshield.gateway.Properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "payshield.gateway")
public record GatewayProperties(
        long maxBodyBytes,
        boolean trustForwardedFor,
        RateLimit rateLimit
) {

    public record RateLimit(
            int loginPerMinute,
            int refreshPerMinute,
            int generalPerMinute
    ) {}
}
