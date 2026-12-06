package com.finassist.category;

import com.finassist.shared.domain.FinancialType;
import com.finassist.shared.web.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "categories")
public class Category extends BaseEntity {

    @Column(name = "user_id")
    private UUID userId;

    @Column(nullable = false, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private FinancialType type;

    @Column(nullable = false, length = 20)
    private String color = "#48d890";

    @Column(length = 40)
    private String icon;

    @Column(nullable = false)
    private boolean essential;

    @Column(nullable = false)
    private boolean archived;

    public boolean isSystem() {
        return userId == null;
    }
}
