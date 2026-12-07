package com.finassist.ai.config;

import com.google.genai.Client;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "finassist.ai.provider", havingValue = "gemini")
public class GeminiConfig {

    @Bean
    public ChatModel chatModel(AiProperties properties) {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            throw new IllegalStateException(
                    "GEMINI_API_KEY é obrigatória quando finassist.ai.provider=gemini.");
        }

        Client client = Client.builder()
                .apiKey(properties.apiKey())
                .build();

        GoogleGenAiChatOptions options = GoogleGenAiChatOptions.builder()
                .model(properties.model())
                .temperature(properties.temperature())
                .maxOutputTokens(properties.maxTokens())
                .build();

        return GoogleGenAiChatModel.builder()
                .genAiClient(client)
                .defaultOptions(options)
                .build();
    }
}
