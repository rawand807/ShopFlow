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
public class CustomerDashboardDto {
    private long totalOrders;
    private BigDecimal totalSpent;
    private long unreadStatusChanges;
    private List<OrderDto> ongoingOrders;
    private List<ReviewDto> recentReviews;
}
