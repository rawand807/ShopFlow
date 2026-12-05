package com.shopflow.backend.dto;

import com.shopflow.backend.entity.CouponType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CouponDto {
    private Long id;
    private String code;
    private CouponType type;
    private BigDecimal discountValue;
    private LocalDateTime expiryDate;
    private int usageLimit;
    private int usedCount;
    private boolean active;
    /** Actif, non expire et non epuise. */
    private boolean valid;
}
