package com.shopflow.backend.mapper;

import com.shopflow.backend.dto.CategoryDto;
import com.shopflow.backend.dto.ProductDetailDto;
import com.shopflow.backend.dto.ProductSummaryDto;
import com.shopflow.backend.dto.ReviewDto;
import com.shopflow.backend.dto.VariantDto;
import com.shopflow.backend.entity.Category;
import com.shopflow.backend.entity.Product;
import com.shopflow.backend.entity.ProductVariant;
import com.shopflow.backend.entity.Review;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

/** Conversion Entity -> DTO pour le catalogue (categories, produits, variantes, avis). */
@Component
public class CatalogMapper {

    // ---------- categories ----------
    public CategoryDto toCategory(Category c, boolean withChildren) {
        CategoryDto dto = CategoryDto.builder()
                .id(c.getId())
                .name(c.getName())
                .description(c.getDescription())
                .parentId(c.getParent() != null ? c.getParent().getId() : null)
                .parentName(c.getParent() != null ? c.getParent().getName() : null)
                .build();
        if (withChildren) {
            dto.setChildren(c.getSubCategories().stream().map(sub -> toCategory(sub, true)).toList());
        }
        return dto;
    }

    // ---------- produits ----------
    public ProductSummaryDto toSummary(Product p) {
        return ProductSummaryDto.builder()
                .id(p.getId())
                .name(p.getName())
                .price(p.getPrice())
                .promoPrice(p.isOnSale() ? p.getPromoPrice() : null)
                .effectivePrice(p.getEffectivePrice())
                .onSale(p.isOnSale())
                .discountPercent(discountPercent(p))
                .image(p.getImages().isEmpty() ? null : p.getImages().get(0))
                .averageRating(p.getAverageRating())
                .reviewCount(p.getReviewCount())
                .stock(p.getStock() == null ? 0 : p.getStock())
                .inStock(p.getStock() != null && p.getStock() > 0)
                .active(p.isActive())
                .soldCount(p.getSoldCount())
                .categoryName(p.getCategories().isEmpty() ? null : p.getCategories().iterator().next().getName())
                .createdAt(p.getCreatedAt())
                .build();
    }

    public ProductDetailDto toDetail(Product p, String sellerName, List<ReviewDto> reviews) {
        return ProductDetailDto.builder()
                .id(p.getId())
                .name(p.getName())
                .description(p.getDescription())
                .price(p.getPrice())
                .promoPrice(p.isOnSale() ? p.getPromoPrice() : null)
                .effectivePrice(p.getEffectivePrice())
                .onSale(p.isOnSale())
                .discountPercent(discountPercent(p))
                .stock(p.getStock() == null ? 0 : p.getStock())
                .inStock(p.getStock() != null && p.getStock() > 0)
                .active(p.isActive())
                .soldCount(p.getSoldCount())
                .averageRating(p.getAverageRating())
                .reviewCount(p.getReviewCount())
                .createdAt(p.getCreatedAt())
                .images(List.copyOf(p.getImages()))
                .categories(p.getCategories().stream().map(c -> toCategory(c, false)).toList())
                .variants(p.getVariants().stream()
                        .sorted(Comparator.comparing(this::sizeSortKey).thenComparing(ProductVariant::getVariantValue))
                        .map(this::toVariant).toList())
                .sellerId(p.getSeller().getId())
                .sellerName(sellerName)
                .reviews(reviews)
                .build();
    }

    public VariantDto toVariant(ProductVariant v) {
        int stock = v.getExtraStock() == null ? 0 : v.getExtraStock();
        return VariantDto.builder()
                .id(v.getId())
                .attribute(v.getAttribute())
                .value(v.getVariantValue())
                .stock(stock)
                .priceDelta(v.getPriceDelta() == null ? BigDecimal.ZERO : v.getPriceDelta())
                .available(stock > 0)
                .build();
    }

    // ---------- avis ----------
    public ReviewDto toReview(Review r) {
        String last = r.getCustomer().getLastName();
        String initial = (last == null || last.isBlank()) ? "" : " " + last.substring(0, 1).toUpperCase() + ".";
        return ReviewDto.builder()
                .id(r.getId())
                .productId(r.getProduct().getId())
                .productName(r.getProduct().getName())
                .productImage(r.getProduct().getImages().isEmpty() ? null : r.getProduct().getImages().get(0))
                .customerName(r.getCustomer().getFirstName() + initial)
                .rating(r.getRating())
                .comment(r.getComment())
                .approved(r.isApproved())
                .createdAt(r.getCreatedAt())
                .build();
    }

    // ---------- utilitaires ----------
    /** Pourcentage de remise arrondi a l'entier (0 si pas de promotion). */
    public int discountPercent(Product p) {
        if (!p.isOnSale()) {
            return 0;
        }
        BigDecimal saved = p.getPrice().subtract(p.getPromoPrice());
        return saved.multiply(BigDecimal.valueOf(100))
                .divide(p.getPrice(), 0, RoundingMode.HALF_UP).intValue();
    }

    /** Les pointures se trient numeriquement (36, 37, ... 42), les autres valeurs apres. */
    private int sizeSortKey(ProductVariant v) {
        try {
            return Integer.parseInt(v.getVariantValue().trim());
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }
}
