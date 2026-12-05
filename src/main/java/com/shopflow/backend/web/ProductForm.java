package com.shopflow.backend.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Formulaire vendeur (creation / modification d'un produit). Les pointures arrivent a part : size_36, size_37... */
@Data
public class ProductForm {

    @NotBlank(message = "Le nom du produit est obligatoire")
    @Size(max = 200, message = "Le nom est limité à 200 caractères")
    private String name;

    @Size(max = 2000, message = "La description est limitée à 2000 caractères")
    private String description;

    @NotNull(message = "Le prix est obligatoire")
    @DecimalMin(value = "0.01", message = "Le prix doit être supérieur à 0")
    private BigDecimal price;

    private BigDecimal promoPrice;

    @Min(value = 0, message = "Le stock ne peut pas être négatif")
    private Integer stock = 0;

    private List<Long> categoryIds = new ArrayList<>();

    /** Une URL d'image par ligne. */
    private String imageUrls;

    private boolean active = true;
}
