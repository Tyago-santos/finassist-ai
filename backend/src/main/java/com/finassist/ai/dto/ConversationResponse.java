package com.finassist.ai.dto;

import com.finassist.ai.memory.ChatConversation;

import java.time.Instant;
import java.util.UUID;

public record ConversationResponse(
        UUID id,
        String title,
        Instant createdAt,
        Instant updatedAt,
        long messageCount
) {
    public static ConversationResponse from(ChatConversation conversation, long messageCount) {
        return new ConversationResponse(conversation.getId(), conversation.getTitle(),
                conversation.getCreatedAt(), conversation.getUpdatedAt(), messageCount);
    }
}
