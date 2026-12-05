package com.shopflow.backend.web;

import com.shopflow.backend.dto.CategoryDto;
import lombok.Value;

/** Vignette de categorie de la page d'accueil. */
@Value
public class CategoryTile {
    CategoryDto category;
    String image;
}
