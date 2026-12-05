package com.shopflow.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Version allegee d'un produit pour les listes (catalogue, accueil, dashboard). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSummaryDto {
    private Long id;
    private String name;
    private BigDecimal price;
    private BigDecimal promoPrice;
    private BigDecimal effectivePrice;
    private boolean onSale;
    /** Pourcentage de remise arrondi (0 si pas de promotion). */
    private int discountPercent;
    private String image;
    private double averageRating;
    private int reviewCount;
    private int stock;
    private boolean inStock;
    private boolean active;
    private int soldCount;
    private String categoryName;
    private LocalDateTime createdAt;
}
