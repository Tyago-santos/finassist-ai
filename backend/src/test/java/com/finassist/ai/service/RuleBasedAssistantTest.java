package com.finassist.ai.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class RuleBasedAssistantTest {

    @Test
    void extractsAmountFromNaturalLanguage() {
        assertThat(RuleBasedAssistant.extractAmount("Comprei R$ 85 de produtos no supermercado"))
                .isEqualByComparingTo(new BigDecimal("85.00"));
        assertThat(RuleBasedAssistant.extractAmount("Consegui economizar 1.234,56 este mês"))
                .isEqualByComparingTo(new BigDecimal("1234.56"));
        assertThat(RuleBasedAssistant.extractAmount("Quero guardar 500 por mês"))
                .isEqualByComparingTo(new BigDecimal("500.00"));
        assertThat(RuleBasedAssistant.extractAmount("Quanto gastei este mês?")).isNull();
    }
}
