package com.shopflow.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateOrderRequest {
    @NotNull(message = "L'adresse de livraison est obligatoire")
    private Long addressId;
}
