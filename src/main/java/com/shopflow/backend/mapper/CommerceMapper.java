package com.shopflow.backend.mapper;

import com.shopflow.backend.config.ShopFlowProperties;
import com.shopflow.backend.dto.CartDto;
import com.shopflow.backend.dto.CartItemDto;
import com.shopflow.backend.dto.CouponDto;
import com.shopflow.backend.dto.OrderDto;
import com.shopflow.backend.dto.OrderItemDto;
import com.shopflow.backend.entity.Cart;
import com.shopflow.backend.entity.CartItem;
import com.shopflow.backend.entity.Coupon;
import com.shopflow.backend.entity.Order;
import com.shopflow.backend.entity.OrderItem;
import com.shopflow.backend.entity.ProductVariant;
import com.shopflow.backend.service.PricingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Conversion Entity -> DTO pour le panier, les commandes et les coupons. */
@Component
@RequiredArgsConstructor
public class CommerceMapper {

    private final PricingService pricing;
    private final ShopFlowProperties props;

    // ---------- panier ----------
    public CartDto toCart(Cart cart) {
        List<CartItemDto> items = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int count = 0;
        boolean allInStock = true;

        for (CartItem ci : cart.getItems()) {
            ProductVariant variant = ci.getVariant();
            int available = variant != null
                    ? (variant.getExtraStock() == null ? 0 : variant.getExtraStock())
                    : (ci.getProduct().getStock() == null ? 0 : ci.getProduct().getStock());
            boolean enough = ci.getProduct().isActive() && available >= ci.getQuantity();
            allInStock &= enough;

            BigDecimal unit = pricing.unitPrice(ci.getProduct(), variant);
            BigDecimal line = unit.multiply(BigDecimal.valueOf(ci.getQuantity()));
            subtotal = subtotal.add(line);
            count += ci.getQuantity();

            items.add(CartItemDto.builder()
                    .id(ci.getId())
                    .productId(ci.getProduct().getId())
                    .productName(ci.getProduct().getName())
                    .image(ci.getProduct().getImages().isEmpty() ? null : ci.getProduct().getImages().get(0))
                    .variantId(variant != null ? variant.getId() : null)
                    .variantLabel(variant != null ? variant.getLabel() : null)
                    .unitPrice(unit)
                    .originalUnitPrice(pricing.originalUnitPrice(ci.getProduct(), variant))
                    .quantity(ci.getQuantity())
                    .lineTotal(line)
                    .availableStock(available)
                    .enoughStock(enough)
                    .build());
        }

        Coupon coupon = cart.getCoupon() != null && cart.getCoupon().isUsable() ? cart.getCoupon() : null;
        PricingService.PriceBreakdown b = pricing.breakdown(subtotal, coupon);
        BigDecimal threshold = props.getFreeShippingThreshold();
        BigDecimal remaining = threshold.subtract(b.subtotal().subtract(b.discount()));

        return CartDto.builder()
                .id(cart.getId())
                .items(items)
                .itemCount(count)
                .subtotal(b.subtotal())
                .discount(b.discount())
                .couponCode(coupon != null ? coupon.getCode() : null)
                .shippingCost(b.shipping())
                .total(b.total())
                .freeShippingThreshold(threshold)
                .remainingForFreeShipping(remaining.signum() > 0 && !items.isEmpty() ? remaining : BigDecimal.ZERO)
                .allInStock(allInStock)
                .build();
    }

    // ---------- commandes ----------
    public OrderDto toOrder(Order o) {
        return toOrder(o, null);
    }

    /**
     * @param sellerId si renseigne, seules les lignes de ce vendeur sont incluses
     *                 (un vendeur ne voit que ses propres articles dans une commande multi-vendeurs).
     */
    public OrderDto toOrder(Order o, Long sellerId) {
        List<OrderItemDto> items = o.getItems().stream()
                .filter(i -> sellerId == null || i.getProduct().getSeller().getId().equals(sellerId))
                .map(this::toOrderItem)
                .toList();
        int itemCount = items.stream().mapToInt(OrderItemDto::getQuantity).sum();

        return OrderDto.builder()
                .id(o.getId())
                .orderNumber(o.getOrderNumber())
                .status(o.getStatus())
                .statusLabel(o.getStatus().getLabel())
                .customerName(o.getCustomer().getFullName())
                .customerEmail(o.getCustomer().getEmail())
                .shippingAddress(o.getShippingAddress())
                .subtotal(o.getSubtotal())
                .discount(o.getDiscount())
                .couponCode(o.getCouponCode())
                .shippingCost(o.getShippingCost())
                .total(o.getTotal())
                .refunded(o.isRefunded())
                .statusUnread(o.isStatusUnread())
                .orderDate(o.getOrderDate())
                .statusUpdatedAt(o.getStatusUpdatedAt())
                .itemCount(itemCount)
                .items(items)
                .allowedNext(o.getStatus().allowedNext().stream().sorted(Comparator.naturalOrder()).toList())
                .cancellable(o.getStatus().isCancellable())
                .build();
    }

    private OrderItemDto toOrderItem(OrderItem i) {
        return OrderItemDto.builder()
                .id(i.getId())
                .productId(i.getProduct().getId())
                .productName(i.getProductName())
                .variantLabel(i.getVariantLabel())
                .image(i.getImageUrl())
                .quantity(i.getQuantity())
                .unitPrice(i.getUnitPrice())
                .lineTotal(i.getLineTotal())
                .build();
    }

    // ---------- coupons ----------
    public CouponDto toCoupon(Coupon c) {
        return CouponDto.builder()
                .id(c.getId())
                .code(c.getCode())
                .type(c.getType())
                .discountValue(c.getDiscountValue())
                .expiryDate(c.getExpiryDate())
                .usageLimit(c.getUsageLimit())
                .usedCount(c.getUsedCount())
                .active(c.isActive())
                .valid(c.isUsable())
                .build();
    }
}
