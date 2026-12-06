package com.finassist.category;

import com.finassist.shared.domain.FinancialType;

import java.util.UUID;

public record CategoryResponse(
        UUID id,
        String name,
        FinancialType type,
        String color,
        String icon,
        boolean essential,
        boolean archived,
        boolean system
) {
    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getType(),
                category.getColor(), category.getIcon(), category.isEssential(), category.isArchived(),
                category.isSystem());
    }
}
