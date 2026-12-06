package com.finassist.category;

import com.finassist.shared.domain.FinancialType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank @Size(max = 80) String name,
        @NotNull FinancialType type,
        @Size(max = 20) String color,
        @Size(max = 40) String icon,
        boolean essential
) {
}
