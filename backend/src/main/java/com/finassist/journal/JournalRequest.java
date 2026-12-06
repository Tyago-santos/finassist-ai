package com.finassist.journal;

import jakarta.validation.constraints.Size;

import java.util.UUID;

public record JournalRequest(
        UUID transactionId,
        @Size(max = 200) String reason,
        boolean planned,
        @Size(max = 1000) String notes
) {
}
