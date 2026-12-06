package com.finassist.shared.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "finassist.security")
public record JwtProperties(String jwtSecret, long accessTokenMinutes, long refreshTokenDays) {
}
