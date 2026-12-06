package com.finassist.journal;

import java.time.Instant;
import java.util.UUID;

public record JournalResponse(
        UUID id,
        UUID transactionId,
        String transactionDescription,
        String reason,
        boolean planned,
        String notes,
        Instant createdAt
) {
}
