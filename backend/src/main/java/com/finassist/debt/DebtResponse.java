package com.finassist.debt;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DebtResponse(
        UUID id,
        String name,
        String creditor,
        BigDecimal originalAmount,
        BigDecimal outstandingAmount,
        BigDecimal paidAmount,
        BigDecimal interestRate,
        int installments,
        BigDecimal installmentAmount,
        LocalDate dueDate,
        DebtStatus status,
        List<DebtPaymentResponse> payments
) {
}
