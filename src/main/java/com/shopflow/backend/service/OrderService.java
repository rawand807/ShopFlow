package com.shopflow.backend.service;

import com.shopflow.backend.dto.OrderDto;
import com.shopflow.backend.dto.PageResponse;
import com.shopflow.backend.entity.Address;
import com.shopflow.backend.entity.Cart;
import com.shopflow.backend.entity.CartItem;
import com.shopflow.backend.entity.Coupon;
import com.shopflow.backend.entity.Order;
import com.shopflow.backend.entity.OrderItem;
import com.shopflow.backend.entity.OrderStatus;
import com.shopflow.backend.entity.Product;
import com.shopflow.backend.entity.ProductVariant;
import com.shopflow.backend.entity.Role;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.exception.ForbiddenOperationException;
import com.shopflow.backend.exception.ResourceNotFoundException;
import com.shopflow.backend.mapper.CommerceMapper;
import com.shopflow.backend.repository.AddressRepository;
import com.shopflow.backend.repository.CartRepository;
import com.shopflow.backend.repository.OrderRepository;
import com.shopflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;

/**
 * Coeur metier : creation de commande depuis le panier (verification finale du stock, coupon, totaux),
 * transitions de statut, annulation avec remise en stock et remboursement simule.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    /** Un vendeur peut faire avancer la commande une fois payee, mais ne peut ni l'annuler ni la marquer payee. */
    private static final Set<OrderStatus> SELLER_ALLOWED = EnumSet.of(
            OrderStatus.PROCESSING, OrderStatus.SHIPPED, OrderStatus.DELIVERED);

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final PricingService pricing;
    private final CouponService couponService;
    private final CommerceMapper mapper;

    // ====================== creation ======================

    @Transactional
    public OrderDto create(Long userId, Long addressId) {
        Cart cart = cartRepository.findByCustomerId(userId)
                .filter(c -> !c.getItems().isEmpty())
                .orElseThrow(() -> new BusinessException("Votre panier est vide"));
        Address address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new BusinessException("Adresse de livraison introuvable"));

        Order order = new Order();
        order.setCustomer(userRepository.getReferenceById(userId));
        order.setStatus(OrderStatus.PENDING);
        order.setShippingAddress(address.toSingleLine());

        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem ci : cart.getItems()) {
            Product product = ci.getProduct();
            ProductVariant variant = ci.getVariant();
            int qty = ci.getQuantity();

            if (!product.isActive()) {
                throw new BusinessException("« " + product.getName() + " » n'est plus disponible, retirez-le du panier");
            }
            // Verification finale du stock puis decrement.
            if (variant != null) {
                int stock = variant.getExtraStock() == null ? 0 : variant.getExtraStock();
                if (stock < qty) {
                    throw new BusinessException("Stock insuffisant pour « " + product.getName() + " » (" + variant.getLabel() + ")");
                }
                variant.setExtraStock(stock - qty);
                product.recomputeStockFromVariants();
            } else {
                int stock = product.getStock() == null ? 0 : product.getStock();
                if (stock < qty) {
                    throw new BusinessException("Stock insuffisant pour « " + product.getName() + " »");
                }
                product.setStock(stock - qty);
            }
            product.setSoldCount(product.getSoldCount() + qty);

            BigDecimal unitPrice = pricing.unitPrice(product, variant);
            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setVariant(variant);
            item.setProductName(product.getName());
            item.setVariantLabel(variant != null ? variant.getLabel() : null);
            item.setImageUrl(product.getImages().isEmpty() ? null : product.getImages().get(0));
            item.setQuantity(qty);
            item.setUnitPrice(unitPrice);
            order.getItems().add(item);
            subtotal = subtotal.add(unitPrice.multiply(BigDecimal.valueOf(qty)));
        }

        Coupon coupon = cart.getCoupon();
        if (coupon != null) {
            if (!coupon.isUsable()) {
                throw new BusinessException("Le code promo n'est plus valide, retirez-le du panier");
            }
            couponService.incrementUsage(coupon);
            order.setCouponCode(coupon.getCode());
        }

        PricingService.PriceBreakdown b = pricing.breakdown(subtotal, coupon);
        order.setSubtotal(b.subtotal());
        order.setDiscount(b.discount());
        order.setShippingCost(b.shipping());
        order.setTotal(b.total());

        order = orderRepository.save(order);
        // Numero unique lisible : ORD-2026-00042
        order.setOrderNumber(String.format("ORD-%d-%05d", LocalDateTime.now().getYear(), order.getId()));

        cart.getItems().clear();
        cart.setCoupon(null);
        log.info("Commande {} creee ({} EUR)", order.getOrderNumber(), order.getTotal());
        return mapper.toOrder(order);
    }

    // ====================== lecture ======================

    /** Detail d'une commande avec controle d'acces. Le client qui la consulte "lit" la notification de statut. */
    @Transactional
    public OrderDto getForActor(Long orderId, Long actorId, Role role) {
        Order order = find(orderId);
        if (role == Role.ADMIN) {
            return mapper.toOrder(order);
        }
        if (role == Role.SELLER) {
            if (!sellsInOrder(order, actorId)) {
                throw new ForbiddenOperationException("Cette commande ne contient aucun de vos produits");
            }
            return mapper.toOrder(order, actorId);
        }
        if (!order.getCustomer().getId().equals(actorId)) {
            throw new ForbiddenOperationException("Cette commande ne vous appartient pas");
        }
        order.setStatusUnread(false);
        return mapper.toOrder(order);
    }

    public PageResponse<OrderDto> myOrders(Long userId, Pageable pageable) {
        return PageResponse.from(orderRepository.findByCustomerId(userId, pageable).map(mapper::toOrder));
    }

    public PageResponse<OrderDto> all(OrderStatus status, Pageable pageable) {
        var page = status == null ? orderRepository.findAll(pageable) : orderRepository.findByStatus(status, pageable);
        return PageResponse.from(page.map(mapper::toOrder));
    }

    /** Commandes contenant au moins un produit du vendeur (statuses null = tous). */
    public PageResponse<OrderDto> sellerOrders(Long sellerId, Set<OrderStatus> statuses, Pageable pageable) {
        Set<OrderStatus> filter = statuses == null || statuses.isEmpty() ? EnumSet.allOf(OrderStatus.class) : statuses;
        return PageResponse.from(orderRepository
                .findDistinctByItemsProductSellerIdAndStatusIn(sellerId, filter, pageable)
                .map(o -> mapper.toOrder(o, sellerId)));
    }

    public long unreadCount(Long userId) {
        return orderRepository.countByCustomerIdAndStatusUnreadTrue(userId);
    }

    // ====================== statuts ======================

    @Transactional
    public OrderDto updateStatus(Long orderId, OrderStatus next, Long actorId, Role role) {
        Order order = find(orderId);
        if (role == Role.SELLER) {
            if (!sellsInOrder(order, actorId)) {
                throw new ForbiddenOperationException("Cette commande ne contient aucun de vos produits");
            }
            if (!SELLER_ALLOWED.contains(next)) {
                throw new ForbiddenOperationException("Un vendeur ne peut pas passer la commande à « " + next.getLabel() + " »");
            }
        } else if (role != Role.ADMIN) {
            throw new ForbiddenOperationException("Seuls les vendeurs et administrateurs changent le statut");
        }
        if (!order.getStatus().canTransitionTo(next)) {
            throw new BusinessException("Impossible de passer de « " + order.getStatus().getLabel()
                    + " » à « " + next.getLabel() + " »");
        }
        if (next == OrderStatus.CANCELLED) {
            restockAndRefund(order);
        }
        order.setStatus(next);
        order.setStatusUpdatedAt(LocalDateTime.now());
        order.setStatusUnread(true);
        return mapper.toOrder(order, role == Role.SELLER ? actorId : null);
    }

    /** Annulation par le client : possible uniquement tant que la commande est PENDING ou PAID. */
    @Transactional
    public OrderDto cancel(Long orderId, Long userId) {
        Order order = find(orderId);
        if (!order.getCustomer().getId().equals(userId)) {
            throw new ForbiddenOperationException("Cette commande ne vous appartient pas");
        }
        if (!order.getStatus().isCancellable()) {
            throw new BusinessException("Cette commande ne peut plus être annulée (statut : " + order.getStatus().getLabel() + ")");
        }
        restockAndRefund(order);
        order.setStatus(OrderStatus.CANCELLED);
        order.setStatusUpdatedAt(LocalDateTime.now());
        order.setStatusUnread(false);
        return mapper.toOrder(order);
    }

    // ====================== interne ======================

    /** Remet les articles en stock ; si la commande etait payee, le remboursement (simule) est enregistre. */
    private void restockAndRefund(Order order) {
        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            ProductVariant variant = item.getVariant();
            if (variant != null) {
                variant.setExtraStock((variant.getExtraStock() == null ? 0 : variant.getExtraStock()) + item.getQuantity());
                product.recomputeStockFromVariants();
            } else {
                product.setStock((product.getStock() == null ? 0 : product.getStock()) + item.getQuantity());
            }
            product.setSoldCount(Math.max(0, product.getSoldCount() - item.getQuantity()));
        }
        if (order.getStatus() == OrderStatus.PAID) {
            order.setRefunded(true);
            log.info("Remboursement simule de {} pour la commande {}", order.getTotal(), order.getOrderNumber());
        }
    }

    private boolean sellsInOrder(Order order, Long sellerId) {
        return order.getItems().stream().anyMatch(i -> i.getProduct().getSeller().getId().equals(sellerId));
    }

    private Order find(Long id) {
        return orderRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Commande introuvable"));
    }
}
