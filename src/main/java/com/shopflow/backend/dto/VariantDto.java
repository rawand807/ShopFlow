package com.shopflow.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VariantDto {
    private Long id;
    private String attribute;
    private String value;
    private int stock;
    private BigDecimal priceDelta;
    private boolean available;
}
