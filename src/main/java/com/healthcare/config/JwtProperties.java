package com.healthcare.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.security.jwt")
public class JwtProperties {

    /** Base64-encoded HMAC signing secret (>= 256 bits). */
    private String secret;

    private long accessTokenExpirationMs = 900_000L;

    private long refreshTokenExpirationMs = 604_800_000L;

    private String issuer = "appointment-scheduling-system";
}
