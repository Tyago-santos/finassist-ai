package com.finassist.shared.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "finassist.cors")
public record CorsProperties(List<String> allowedOrigins) {
}
