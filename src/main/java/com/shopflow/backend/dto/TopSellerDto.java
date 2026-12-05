package com.shopflow.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TopSellerDto {
    private Long sellerId;
    private String storeName;
    private BigDecimal revenue;
}
