package com.shopflow.backend.repository;

import com.shopflow.backend.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    Page<Review> findByProductIdAndApprovedTrue(Long productId, Pageable pageable);

    Page<Review> findByApprovedFalse(Pageable pageable);

    Page<Review> findByCustomerId(Long customerId, Pageable pageable);

    boolean existsByCustomerIdAndProductId(Long customerId, Long productId);

    long countByApprovedFalse();

    /** Une ligne : [moyenne des notes, nombre d'avis] pour les avis approuves d'un produit. */
    @Query("select avg(r.rating), count(r) from Review r where r.product.id = :productId and r.approved = true")
    List<Object[]> ratingStats(@Param("productId") Long productId);

    /** Note moyenne des avis approuves sur l'ensemble des produits d'un vendeur (null si aucun avis). */
    @Query("select avg(r.rating) from Review r where r.product.seller.id = :sellerId and r.approved = true")
    Double averageForSeller(@Param("sellerId") Long sellerId);
}
