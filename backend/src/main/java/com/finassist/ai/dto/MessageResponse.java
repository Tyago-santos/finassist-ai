package com.finassist.ai.dto;

import com.finassist.ai.memory.ChatMessage;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MessageResponse(
        UUID id,
        String role,
        String content,
        List<String> toolsUsed,
        Instant createdAt
) {
    public static MessageResponse from(ChatMessage message) {
        List<String> tools = message.getToolsUsed() == null || message.getToolsUsed().isBlank()
                ? List.of() : List.of(message.getToolsUsed().split(","));
        return new MessageResponse(message.getId(), message.getRole(), message.getContent(), tools,
                message.getCreatedAt());
    }
}
