package com.finassist.subscription;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record SubscriptionResponse(
        UUID id,
        String name,
        BigDecimal amount,
        Frequency frequency,
        int billingDay,
        UUID categoryId,
        String categoryName,
        UUID accountId,
        String accountName,
        SubscriptionStatus status,
        BigDecimal monthlyCost,
        BigDecimal annualCost,
        LocalDate nextBillingDate
) {
}
