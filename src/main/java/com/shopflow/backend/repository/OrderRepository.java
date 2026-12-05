package com.shopflow.backend.repository;

import com.shopflow.backend.entity.Order;
import com.shopflow.backend.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    // ---------- client ----------
    Page<Order> findByCustomerId(Long customerId, Pageable pageable);

    Page<Order> findByCustomerIdAndStatusIn(Long customerId, Collection<OrderStatus> statuses, Pageable pageable);

    long countByCustomerId(Long customerId);

    long countByCustomerIdAndStatusUnreadTrue(Long customerId);

    /** Achat verifie : le client a-t-il recu ce produit ? (pour autoriser un avis) */
    boolean existsByCustomerIdAndStatusAndItemsProductId(Long customerId, OrderStatus status, Long productId);

    // ---------- admin ----------
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    long countByStatus(OrderStatus status);

    @Query("select sum(o.total) from Order o where o.status in :statuses")
    BigDecimal sumTotalByStatusIn(@Param("statuses") Collection<OrderStatus> statuses);

    /** Lignes : [productId, productName, unites vendues]. */
    @Query("select i.product.id, i.productName, sum(i.quantity) from OrderItem i "
            + "where i.order.status in :statuses "
            + "group by i.product.id, i.productName "
            + "order by sum(i.quantity) desc")
    List<Object[]> findTopProducts(@Param("statuses") Collection<OrderStatus> statuses, Pageable pageable);

    /** Lignes : [sellerId, chiffre d'affaires]. */
    @Query("select i.product.seller.id, sum(i.unitPrice * i.quantity) from OrderItem i "
            + "where i.order.status in :statuses "
            + "group by i.product.seller.id "
            + "order by sum(i.unitPrice * i.quantity) desc")
    List<Object[]> findTopSellers(@Param("statuses") Collection<OrderStatus> statuses, Pageable pageable);

    // ---------- vendeur ----------
    Page<Order> findDistinctByItemsProductSellerIdAndStatusIn(Long sellerId, Collection<OrderStatus> statuses, Pageable pageable);

    @Query("select sum(i.unitPrice * i.quantity) from OrderItem i "
            + "where i.product.seller.id = :sellerId and i.order.status in :statuses")
    BigDecimal sumRevenueBySeller(@Param("sellerId") Long sellerId,
                                  @Param("statuses") Collection<OrderStatus> statuses);

    @Query("select count(distinct i.order.id) from OrderItem i "
            + "where i.product.seller.id = :sellerId and i.order.status in :statuses")
    long countOrdersBySeller(@Param("sellerId") Long sellerId,
                             @Param("statuses") Collection<OrderStatus> statuses);

    // ---------- client : depenses ----------
    @Query("select sum(o.total) from Order o where o.customer.id = :customerId and o.status in :statuses")
    BigDecimal sumTotalByCustomerAndStatusIn(@Param("customerId") Long customerId,
                                             @Param("statuses") Collection<OrderStatus> statuses);
}
