package com.shopflow.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SellerDashboardDto {
    private String storeName;
    private BigDecimal totalRevenue;
    /** Commandes payees a preparer ou a expedier. */
    private long ordersToProcess;
    private long totalProducts;
    private int lowStockThreshold;
    private List<ProductSummaryDto> lowStockProducts;
    private List<OrderDto> recentOrders;
}
