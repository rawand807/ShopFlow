package com.shopflow.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CategoryRequest {
    @NotBlank(message = "Le nom de la catégorie est obligatoire")
    @Size(max = 120)
    private String name;

    @Size(max = 500)
    private String description;

    /** Null pour une categorie racine. */
    private Long parentId;
}
