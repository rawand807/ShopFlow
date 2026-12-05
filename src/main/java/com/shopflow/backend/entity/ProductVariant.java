package com.shopflow.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Variante d'un produit : pour les chaussures, une pointure avec son propre stock. */
@Entity
@Table(name = "product_variants")
@Getter
@Setter
@NoArgsConstructor
public class ProductVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    /** Ex : "Taille", "Couleur". */
    @Column(name = "attribute_name", nullable = false)
    private String attribute;

    /** Ex : "42". */
    @Column(name = "variant_value", nullable = false)
    private String variantValue;

    @Column(nullable = false)
    private Integer extraStock = 0;

    @Column(precision = 10, scale = 2)
    private BigDecimal priceDelta = BigDecimal.ZERO;

    @Version
    private Long version;

    public String getLabel() {
        return attribute + " " + variantValue;
    }
}
