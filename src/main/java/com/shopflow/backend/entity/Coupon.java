package com.shopflow.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "coupons")
@Getter
@Setter
@NoArgsConstructor
public class Coupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CouponType type;

    /** Pourcentage (PERCENT) ou montant fixe (FIXED). */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal discountValue;

    private LocalDateTime expiryDate;

    /** 0 = utilisations illimitees. */
    @Column(name = "usage_limit")
    private int usageLimit;

    private int usedCount;

    private boolean active = true;

    /** Utilisable maintenant : actif, non expire et pas encore epuise. */
    public boolean isUsable() {
        boolean notExpired = expiryDate == null || expiryDate.isAfter(LocalDateTime.now());
        boolean notExhausted = usageLimit <= 0 || usedCount < usageLimit;
        return active && notExpired && notExhausted;
    }
}
