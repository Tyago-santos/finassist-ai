package com.finassist.account;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AccountRequest(
        @NotBlank @Size(max = 120) String name,
        @NotNull AccountType type,
        @NotNull @Digits(integer = 13, fraction = 2) BigDecimal initialBalance,
        @Size(max = 20) String color,
        @Size(max = 40) String icon
) {
}
