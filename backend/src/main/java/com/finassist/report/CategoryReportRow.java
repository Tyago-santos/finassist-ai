package com.finassist.report;

import java.math.BigDecimal;

public record CategoryReportRow(
        String categoryId,
        String name,
        String color,
        String icon,
        BigDecimal total,
        BigDecimal percentage,
        long count
) {
}
