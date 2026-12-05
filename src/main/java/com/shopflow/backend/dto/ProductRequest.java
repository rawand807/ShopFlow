package com.shopflow.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class ProductRequest {
    @NotBlank(message = "Le nom du produit est obligatoire")
    @Size(max = 200)
    private String name;

    @Size(max = 2000)
    private String description;

    @NotNull(message = "Le prix est obligatoire")
    @DecimalMin(value = "0.01", message = "Le prix doit être supérieur à 0")
    private BigDecimal price;

    /** Prix promotionnel : doit rester inferieur au prix normal. */
    @DecimalMin(value = "0.00", message = "Le prix promo ne peut pas être négatif")
    private BigDecimal promoPrice;

    /** Stock utilise uniquement si le produit n'a pas de variantes. */
    @Min(value = 0, message = "Le stock ne peut pas être négatif")
    private Integer stock = 0;

    private List<Long> categoryIds = new ArrayList<>();

    /** URLs d'images (distantes ou renvoyees par /api/upload/image). */
    private List<String> images = new ArrayList<>();

    @Valid
    private List<VariantRequest> variants = new ArrayList<>();

    private Boolean active;
}
