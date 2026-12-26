package com.finassist.account;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AccountRequest(
        @NotBlank(message = "Informe o nome da conta.")
        @Size(max = 120, message = "O nome da conta deve ter no máximo 120 caracteres.")
        String name,

        @NotNull(message = "Selecione o tipo da conta.")
        AccountType type,

        @NotNull(message = "Informe o saldo inicial.")
        @Digits(integer = 13, fraction = 2, message = "Saldo inicial inválido. Use até 2 casas decimais.")
        BigDecimal initialBalance,

        @Size(max = 20, message = "Cor inválida.")
        String color,

        @Size(max = 40, message = "Ícone inválido.")
        String icon
) {
}
