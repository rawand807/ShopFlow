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
public class CartItemDto {
    private Long id;
    private Long productId;
    private String productName;
    private String image;
    private Long variantId;
    private String variantLabel;
    private BigDecimal unitPrice;
    private BigDecimal originalUnitPrice;
    private int quantity;
    private BigDecimal lineTotal;
    /** Stock encore disponible pour cette ligne (variante ou produit). */
    private int availableStock;
    private boolean enoughStock;
}
