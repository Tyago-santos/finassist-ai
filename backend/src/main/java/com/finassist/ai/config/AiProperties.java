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
        boolean supported = "openai".equalsIgnoreCase(provider) || "gemini".equalsIgnoreCase(provider);
        return supported && apiKey != null && !apiKey.isBlank();
    }
}
