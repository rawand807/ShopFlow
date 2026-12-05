package com.shopflow.backend.dto;

import com.shopflow.backend.entity.CouponType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CouponRequest {
    @NotBlank(message = "Le code est obligatoire")
    @Size(max = 50)
    private String code;

    @NotNull(message = "Le type est obligatoire")
    private CouponType type;

    @NotNull(message = "La valeur est obligatoire")
    @DecimalMin(value = "0.01", message = "La valeur doit être supérieure à 0")
    private BigDecimal discountValue;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime expiryDate;

    /** 0 = illimite. */
    @Min(value = 0, message = "La limite d'utilisations ne peut pas être négative")
    private int usageLimit;

    private boolean active = true;
}
