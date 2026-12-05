package com.shopflow.backend.repository;

import com.shopflow.backend.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

/**
 * Les recherches complexes (filtres combines, pagination, tri) passent par
 * {@link ProductSpecifications} grace a {@link JpaSpecificationExecutor}.
 */
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    Optional<Product> findByIdAndActiveTrue(Long id);

    Page<Product> findBySellerId(Long sellerId, Pageable pageable);

    long countBySellerId(Long sellerId);

    long countByActiveTrue();

    boolean existsByCategoriesId(Long categoryId);

    /** Produits actifs d'un vendeur dont le stock total est sous le seuil (alerte vendeur). */
    List<Product> findBySellerIdAndActiveTrueAndStockLessThanOrderByStockAsc(Long sellerId, Integer threshold);
}
