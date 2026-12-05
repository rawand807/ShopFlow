package com.shopflow.backend.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Set;

/** Criteres de recherche du catalogue. Tous les champs sont optionnels. */
@Data
public class ProductFilter {
    private String q;
    /** Categorie choisie + ses sous-categories (resolu par le service). */
    private Set<Long> categoryIds;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Double minRating;
    /** Pointure recherchee : ne garde que les produits dont cette taille est en stock. */
    private String size;
    private Boolean onSale;
    private Boolean inStockOnly;
    private Long sellerId;
    /** Vrai pour le catalogue public ; faux pour l'espace vendeur/admin. */
    private boolean activeOnly = true;
}
