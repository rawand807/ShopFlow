package com.shopflow.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CouponCodeRequest {
    @NotBlank(message = "Le code promo est obligatoire")
    private String code;
}
