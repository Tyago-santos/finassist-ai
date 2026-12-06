package com.finassist.asset;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AssetRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 30) String type,
        @NotNull @DecimalMin("0.00") @Digits(integer = 13, fraction = 2) BigDecimal value,
        @Size(max = 500) String notes
) {
}
