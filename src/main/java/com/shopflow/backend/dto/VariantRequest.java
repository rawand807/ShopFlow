package com.shopflow.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VariantRequest {
    /** Ex : "Taille". */
    private String attribute = "Taille";

    @NotBlank(message = "La valeur de la variante est obligatoire")
    private String value;

    @NotNull
    @Min(value = 0, message = "Le stock ne peut pas être négatif")
    private Integer stock;

    private BigDecimal priceDelta = BigDecimal.ZERO;

    public VariantRequest(String attribute, String value, Integer stock) {
        this.attribute = attribute;
        this.value = value;
        this.stock = stock;
    }
}
