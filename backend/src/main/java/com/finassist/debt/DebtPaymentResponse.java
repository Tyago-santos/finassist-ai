package com.finassist.debt;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DebtPaymentResponse(UUID id, BigDecimal amount, LocalDate paidAt, String note) {
}
