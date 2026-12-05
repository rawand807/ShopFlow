package com.shopflow.backend.repository;

import com.shopflow.backend.entity.Cart;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CartRepository extends JpaRepository<Cart, Long> {
    Optional<Cart> findByCustomerId(Long customerId);

    /** Retire un coupon supprime de tous les paniers qui l'utilisaient. */
    @Modifying(clearAutomatically = true)
    @Query("update Cart c set c.coupon = null where c.coupon.id = :couponId")
    void clearCoupon(@Param("couponId") Long couponId);
}
