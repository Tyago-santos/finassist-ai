package com.finassist.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "finassist.ai")
public record AiProperties(
        String provider,
        String baseUrl,
        String apiKey,
        String model,
        double temperature,
        int maxTokens
) {
    public boolean llmEnabled() {
        return "openai".equalsIgnoreCase(provider) && apiKey != null && !apiKey.isBlank();
    }
}
