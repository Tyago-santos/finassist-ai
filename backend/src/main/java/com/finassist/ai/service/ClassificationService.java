package com.finassist.ai.service;

import com.finassist.ai.dto.ClassificationSuggestion;
import com.finassist.category.CategoryResponse;
import com.finassist.category.CategoryService;
import com.finassist.shared.domain.FinancialType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ClassificationService {

    private static final Map<String, String> EXPENSE_KEYWORDS = new LinkedHashMap<>();
    private static final Map<String, String> INCOME_KEYWORDS = new LinkedHashMap<>();

    static {
        EXPENSE_KEYWORDS.put("supermercado", "Alimentação");
        EXPENSE_KEYWORDS.put("mercado", "Alimentação");
        EXPENSE_KEYWORDS.put("padaria", "Alimentação");
        EXPENSE_KEYWORDS.put("restaurante", "Alimentação");
        EXPENSE_KEYWORDS.put("lanche", "Alimentação");
        EXPENSE_KEYWORDS.put("uber", "Transporte");
        EXPENSE_KEYWORDS.put("onibus", "Transporte");
        EXPENSE_KEYWORDS.put("gasolina", "Transporte");
        EXPENSE_KEYWORDS.put("combustivel", "Transporte");
        EXPENSE_KEYWORDS.put("aluguel", "Moradia");
        EXPENSE_KEYWORDS.put("condominio", "Moradia");
        EXPENSE_KEYWORDS.put("energia", "Moradia");
        EXPENSE_KEYWORDS.put("farmacia", "Saúde");
        EXPENSE_KEYWORDS.put("medico", "Saúde");
        EXPENSE_KEYWORDS.put("consulta", "Saúde");
        EXPENSE_KEYWORDS.put("curso", "Educação");
        EXPENSE_KEYWORDS.put("escola", "Educação");
        EXPENSE_KEYWORDS.put("cinema", "Lazer");
        EXPENSE_KEYWORDS.put("netflix", "Assinaturas");
        EXPENSE_KEYWORDS.put("spotify", "Assinaturas");
        EXPENSE_KEYWORDS.put("assinatura", "Assinaturas");
        EXPENSE_KEYWORDS.put("loja", "Compras");
        EXPENSE_KEYWORDS.put("compra", "Compras");
        INCOME_KEYWORDS.put("salario", "Salário");
        INCOME_KEYWORDS.put("recebi", "Outros");
        INCOME_KEYWORDS.put("freelance", "Freelance");
        INCOME_KEYWORDS.put("vendi", "Vendas");
        INCOME_KEYWORDS.put("investimento", "Investimentos");
    }

    private final CategoryService categoryService;

    public ClassificationService(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @Transactional(readOnly = true)
    public ClassificationSuggestion suggest(String rawText) {
        String normalized = Normalizer.normalize(rawText, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        FinancialType type = FinancialType.EXPENSE;
        String categoryName = "Outros";
        boolean matched = false;

        for (var entry : INCOME_KEYWORDS.entrySet()) {
            if (normalized.contains(entry.getKey())) {
                type = FinancialType.INCOME;
                categoryName = entry.getValue();
                matched = true;
                break;
            }
        }
        if (!matched) {
            for (var entry : EXPENSE_KEYWORDS.entrySet()) {
                if (normalized.contains(entry.getKey())) {
                    categoryName = entry.getValue();
                    matched = true;
                    break;
                }
            }
        }

        BigDecimal amount = RuleBasedAssistant.extractAmount(rawText);
        List<CategoryResponse> categories = categoryService.list(false);
        FinancialType resolvedType = type;
        String desired = categoryName;
        CategoryResponse category = categories.stream()
                .filter(c -> c.type() == resolvedType && c.name().equalsIgnoreCase(desired))
                .findFirst()
                .orElseGet(() -> categories.stream()
                        .filter(c -> c.type() == resolvedType && c.name().equalsIgnoreCase("Outros"))
                        .findFirst().orElse(null));

        double confidence = amount != null && matched ? 0.92 : amount != null ? 0.68 : matched ? 0.6 : 0.4;
        String description = rawText.trim();
        if (description.length() > 180) {
            description = description.substring(0, 180);
        }
        String explanation = "Sugestão gerada a partir do texto informado. Confirme os dados antes de registrar a movimentação.";
        return new ClassificationSuggestion(type, category == null ? null : category.id(),
                category == null ? "Outros" : category.name(), description, amount, confidence, explanation);
    }
}
