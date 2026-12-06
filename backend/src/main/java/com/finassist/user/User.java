package com.finassist.user;

import com.finassist.shared.web.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 180)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 3)
    private String currency = "BRL";

    @Column(nullable = false, length = 10)
    private String locale = "pt-BR";

    @Column(nullable = false, length = 10)
    private String theme = "dark";

    @Column(name = "emergency_fund_months", nullable = false)
    private int emergencyFundMonths = 6;

    @Column(name = "emergency_fund_saved", nullable = false, precision = 15, scale = 2)
    private BigDecimal emergencyFundSaved = BigDecimal.ZERO;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public boolean isDeleted() {
        return deletedAt != null;
    }
}
