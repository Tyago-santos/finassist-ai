package com.finassist.asset;

import com.finassist.shared.web.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "liabilities")
public class Liability extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 30)
    private String type = "OTHER";

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal value = BigDecimal.ZERO;

    @Column(length = 500)
    private String notes;
}
