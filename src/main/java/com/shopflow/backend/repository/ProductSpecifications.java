package com.shopflow.backend.repository;

import com.shopflow.backend.dto.ProductFilter;
import com.shopflow.backend.entity.Category;
import com.shopflow.backend.entity.Product;
import com.shopflow.backend.entity.ProductVariant;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Construit dynamiquement la requete du catalogue a partir des filtres choisis. */
public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    public static Specification<Product> fromFilter(ProductFilter f) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (f.isActiveOnly()) {
                predicates.add(cb.isTrue(root.get("active")));
            }

            if (f.getQ() != null && !f.getQ().isBlank()) {
                String like = "%" + f.getQ().trim().toLowerCase() + "%";
                Join<Product, Category> categoryJoin = root.join("categories", JoinType.LEFT);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), like),
                        cb.like(cb.lower(root.get("description")), like),
                        cb.like(cb.lower(categoryJoin.get("name")), like)));
                query.distinct(true);
            }

            if (f.getCategoryIds() != null && !f.getCategoryIds().isEmpty()) {
                Join<Product, Category> categoryJoin = root.join("categories", JoinType.INNER);
                predicates.add(categoryJoin.get("id").in(f.getCategoryIds()));
                query.distinct(true);
            }

            // Le prix compare est le prix reellement paye : promo si elle existe, sinon prix normal.
            var effectivePrice = cb.coalesce(root.<BigDecimal>get("promoPrice"), root.<BigDecimal>get("price"));
            if (f.getMinPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(effectivePrice, f.getMinPrice()));
            }
            if (f.getMaxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(effectivePrice, f.getMaxPrice()));
            }

            if (f.getMinRating() != null && f.getMinRating() > 0) {
                predicates.add(cb.greaterThanOrEqualTo(root.<Double>get("averageRating"), f.getMinRating()));
            }

            if (f.getSize() != null && !f.getSize().isBlank()) {
                Join<Product, ProductVariant> variantJoin = root.join("variants", JoinType.INNER);
                predicates.add(cb.equal(variantJoin.get("variantValue"), f.getSize().trim()));
                predicates.add(cb.greaterThan(variantJoin.<Integer>get("extraStock"), 0));
                query.distinct(true);
            }

            if (Boolean.TRUE.equals(f.getOnSale())) {
                predicates.add(cb.isNotNull(root.get("promoPrice")));
                predicates.add(cb.greaterThan(root.<BigDecimal>get("promoPrice"), BigDecimal.ZERO));
                predicates.add(cb.lessThan(root.<BigDecimal>get("promoPrice"), root.<BigDecimal>get("price")));
            }

            if (Boolean.TRUE.equals(f.getInStockOnly())) {
                predicates.add(cb.greaterThan(root.<Integer>get("stock"), 0));
            }

            if (f.getSellerId() != null) {
                predicates.add(cb.equal(root.get("seller").get("id"), f.getSellerId()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
