package com.shopflow.backend.dto;

import com.shopflow.backend.entity.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderDto {
    private Long id;
    private String orderNumber;
    private OrderStatus status;
    private String statusLabel;
    private String customerName;
    private String customerEmail;
    private String shippingAddress;
    private BigDecimal subtotal;
    private BigDecimal discount;
    private String couponCode;
    private BigDecimal shippingCost;
    private BigDecimal total;
    private boolean refunded;
    /** "isNew" : le statut a change depuis la derniere visite du client. */
    private boolean statusUnread;
    private LocalDateTime orderDate;
    private LocalDateTime statusUpdatedAt;
    private int itemCount;
    private List<OrderItemDto> items;
    /** Statuts vers lesquels la commande peut evoluer. */
    private List<OrderStatus> allowedNext;
    private boolean cancellable;
}
