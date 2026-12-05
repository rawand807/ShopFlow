package com.shopflow.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "products", indexes = {
        @Index(name = "idx_product_active", columnList = "active"),
        @Index(name = "idx_product_seller", columnList = "seller_id")
})
@Getter
@Setter
@NoArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    /** Prix promotionnel (null = pas de promotion). */
    @Column(precision = 10, scale = 2)
    private BigDecimal promoPrice;

    /** Stock total : somme des stocks des variantes quand il y en a. */
    @Column(nullable = false)
    private Integer stock = 0;

    private boolean active = true;

    /** Nombre d'unites vendues (sert au tri par popularite). */
    private int soldCount;

    /** Note moyenne des avis approuves (0 si aucun avis). */
    private double averageRating;

    private int reviewCount;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private User seller;

    @ManyToMany(fetch = FetchType.LAZY)
    @BatchSize(size = 50)
    @JoinTable(name = "product_category",
            joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id"))
    private Set<Category> categories = new LinkedHashSet<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @BatchSize(size = 50)
    @CollectionTable(name = "product_images", joinColumns = @JoinColumn(name = "product_id"))
    @Column(name = "url", length = 500)
    @OrderColumn(name = "image_order")
    private List<String> images = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 50)
    @OrderBy("id ASC")
    private List<ProductVariant> variants = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public boolean isOnSale() {
        return promoPrice != null && promoPrice.signum() > 0 && promoPrice.compareTo(price) < 0;
    }

    /** Prix effectivement paye (promo si elle existe). */
    public BigDecimal getEffectivePrice() {
        return isOnSale() ? promoPrice : price;
    }

    /** Recalcule le stock total a partir des variantes (si le produit en a). */
    public void recomputeStockFromVariants() {
        if (!variants.isEmpty()) {
            stock = variants.stream()
                    .mapToInt(v -> v.getExtraStock() == null ? 0 : v.getExtraStock())
                    .sum();
        }
    }
}
