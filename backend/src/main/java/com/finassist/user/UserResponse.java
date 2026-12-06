package com.finassist.user;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String name,
        String email,
        String currency,
        String locale,
        String theme,
        int emergencyFundMonths,
        java.math.BigDecimal emergencyFundSaved,
        Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getCurrency(),
                user.getLocale(), user.getTheme(), user.getEmergencyFundMonths(),
                user.getEmergencyFundSaved(), user.getCreatedAt());
    }
}
