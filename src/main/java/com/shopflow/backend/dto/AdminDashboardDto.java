package com.shopflow.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardDto {
    private BigDecimal totalRevenue;
    private long totalOrders;
    private long totalUsers;
    private long activeProducts;
    private long pendingReviews;
    /** Nombre de commandes par statut. */
    private Map<String, Long> ordersByStatus;
    private List<TopProductDto> topProducts;
    private List<TopSellerDto> topSellers;
    private List<OrderDto> recentOrders;
}
