package com.shopflow.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewDto {
    private Long id;
    private Long productId;
    private String productName;
    private String productImage;
    /** Prenom + initiale du nom (ex : "Sarra B."). */
    private String customerName;
    private int rating;
    private String comment;
    private boolean approved;
    private LocalDateTime createdAt;
}
