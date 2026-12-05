package com.shopflow.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartDto {
    private Long id;
    private List<CartItemDto> items;
    /** Nombre total d'articles (somme des quantites). */
    private int itemCount;
    private BigDecimal subtotal;
    private BigDecimal discount;
    private String couponCode;
    private BigDecimal shippingCost;
    /** Total TTC. */
    private BigDecimal total;
    private BigDecimal freeShippingThreshold;
    /** Montant restant pour obtenir la livraison offerte (0 si deja atteint). */
    private BigDecimal remainingForFreeShipping;
    private boolean allInStock;
}
