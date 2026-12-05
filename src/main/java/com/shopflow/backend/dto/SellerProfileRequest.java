package com.shopflow.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SellerProfileRequest {
    @NotBlank(message = "Le nom de la boutique est obligatoire")
    @Size(max = 120)
    private String storeName;

    @Size(max = 1000)
    private String description;

    @Size(max = 500)
    private String logo;
}
