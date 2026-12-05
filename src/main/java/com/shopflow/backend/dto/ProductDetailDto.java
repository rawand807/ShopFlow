package com.shopflow.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductDetailDto {
    private Long id;
    private String name;
    private String description;
    private BigDecimal price;
    private BigDecimal promoPrice;
    private BigDecimal effectivePrice;
    private boolean onSale;
    private int discountPercent;
    private int stock;
    private boolean inStock;
    private boolean active;
    private int soldCount;
    private double averageRating;
    private int reviewCount;
    private LocalDateTime createdAt;
    private List<String> images;
    private List<CategoryDto> categories;
    private List<VariantDto> variants;
    private Long sellerId;
    private String sellerName;
    /** Premiers avis approuves (la liste complete est paginee via /api/reviews/product/{id}). */
    private List<ReviewDto> reviews;
}
