package com.shopflow.backend.service;

import com.shopflow.backend.config.ShopFlowProperties;
import com.shopflow.backend.dto.AdminDashboardDto;
import com.shopflow.backend.dto.CustomerDashboardDto;
import com.shopflow.backend.dto.OrderDto;
import com.shopflow.backend.dto.ProductSummaryDto;
import com.shopflow.backend.dto.SellerDashboardDto;
import com.shopflow.backend.dto.TopProductDto;
import com.shopflow.backend.dto.TopSellerDto;
import com.shopflow.backend.entity.OrderStatus;
import com.shopflow.backend.entity.Product;
import com.shopflow.backend.entity.SellerProfile;
import com.shopflow.backend.entity.User;
import com.shopflow.backend.mapper.CatalogMapper;
import com.shopflow.backend.mapper.CommerceMapper;
import com.shopflow.backend.repository.OrderRepository;
import com.shopflow.backend.repository.ProductRepository;
import com.shopflow.backend.repository.ReviewRepository;
import com.shopflow.backend.repository.SellerProfileRepository;
import com.shopflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final CommerceMapper commerceMapper;
    private final CatalogMapper catalogMapper;
    private final ShopFlowProperties props;

    private static final Sort RECENT = Sort.by(Sort.Direction.DESC, "orderDate");

    public AdminDashboardDto admin() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (OrderStatus s : OrderStatus.values()) {
            byStatus.put(s.name(), orderRepository.countByStatus(s));
        }

        List<TopProductDto> topProducts = new ArrayList<>();
        for (Object[] row : orderRepository.findTopProducts(OrderStatus.revenueStatuses(), PageRequest.of(0, 5))) {
            Long productId = ((Number) row[0]).longValue();
            String image = productRepository.findById(productId)
                    .filter(p -> !p.getImages().isEmpty()).map(p -> p.getImages().get(0)).orElse(null);
            topProducts.add(new TopProductDto(productId, (String) row[1], image, ((Number) row[2]).longValue()));
        }

        List<TopSellerDto> topSellers = new ArrayList<>();
        for (Object[] row : orderRepository.findTopSellers(OrderStatus.revenueStatuses(), PageRequest.of(0, 5))) {
            Long sellerId = ((Number) row[0]).longValue();
            String name = sellerProfileRepository.findByUserId(sellerId).map(SellerProfile::getStoreName)
                    .orElseGet(() -> userRepository.findById(sellerId).map(User::getFullName).orElse("Vendeur #" + sellerId));
            topSellers.add(new TopSellerDto(sellerId, name, new BigDecimal(row[1].toString())));
        }

        List<OrderDto> recent = orderRepository.findAll(PageRequest.of(0, 8, RECENT)).stream()
                .map(commerceMapper::toOrder).toList();

        return AdminDashboardDto.builder()
                .totalRevenue(orElseZero(orderRepository.sumTotalByStatusIn(OrderStatus.revenueStatuses())))
                .totalOrders(orderRepository.count())
                .totalUsers(userRepository.count())
                .activeProducts(productRepository.countByActiveTrue())
                .pendingReviews(reviewRepository.countByApprovedFalse())
                .ordersByStatus(byStatus)
                .topProducts(topProducts)
                .topSellers(topSellers)
                .recentOrders(recent)
                .build();
    }

    public SellerDashboardDto seller(Long sellerId) {
        String storeName = sellerProfileRepository.findByUserId(sellerId).map(SellerProfile::getStoreName).orElse("Ma boutique");
        List<ProductSummaryDto> lowStock = productRepository
                .findBySellerIdAndActiveTrueAndStockLessThanOrderByStockAsc(sellerId, props.getLowStockThreshold())
                .stream().limit(10).map(catalogMapper::toSummary).toList();
        List<OrderDto> recent = orderRepository
                .findDistinctByItemsProductSellerIdAndStatusIn(sellerId, EnumSet.allOf(OrderStatus.class), PageRequest.of(0, 6, RECENT))
                .stream().map(o -> commerceMapper.toOrder(o, sellerId)).toList();

        return SellerDashboardDto.builder()
                .storeName(storeName)
                .totalRevenue(orElseZero(orderRepository.sumRevenueBySeller(sellerId, OrderStatus.revenueStatuses())))
                .ordersToProcess(orderRepository.countOrdersBySeller(sellerId, EnumSet.of(OrderStatus.PAID, OrderStatus.PROCESSING)))
                .totalProducts(productRepository.countBySellerId(sellerId))
                .lowStockThreshold(props.getLowStockThreshold())
                .lowStockProducts(lowStock)
                .recentOrders(recent)
                .build();
    }

    @Transactional
    public CustomerDashboardDto customer(Long customerId) {
        List<OrderDto> ongoing = orderRepository
                .findByCustomerIdAndStatusIn(customerId, OrderStatus.ongoingStatuses(), PageRequest.of(0, 5, RECENT))
                .stream().map(commerceMapper::toOrder).toList();
        return CustomerDashboardDto.builder()
                .totalOrders(orderRepository.countByCustomerId(customerId))
                .totalSpent(orElseZero(orderRepository.sumTotalByCustomerAndStatusIn(customerId, OrderStatus.revenueStatuses())))
                .unreadStatusChanges(orderRepository.countByCustomerIdAndStatusUnreadTrue(customerId))
                .ongoingOrders(ongoing)
                .recentReviews(reviewRepository
                        .findByCustomerId(customerId, PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createdAt")))
                        .stream().map(catalogMapper::toReview).toList())
                .build();
    }

    private BigDecimal orElseZero(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
