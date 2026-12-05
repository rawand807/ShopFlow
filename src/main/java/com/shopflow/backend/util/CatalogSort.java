package com.shopflow.backend.util;

import org.springframework.data.domain.Sort;

/** Traduit le parametre "sort" du catalogue en tri JPA (prix, popularite, nouveautes, note). */
public final class CatalogSort {

    private CatalogSort() {
    }

    public static Sort of(String key) {
        if (key == null) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        return switch (key) {
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "price").and(Sort.by("id"));
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price").and(Sort.by("id"));
            case "popular" -> Sort.by(Sort.Direction.DESC, "soldCount").and(Sort.by("id"));
            case "rating" -> Sort.by(Sort.Direction.DESC, "averageRating", "reviewCount").and(Sort.by("id"));
            default -> Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id"));
        };
    }
}
