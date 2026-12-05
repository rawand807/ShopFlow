package com.shopflow.backend.web;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Une ligne de la grille de pointures du formulaire produit (stock null = pointure non proposee). */
@Getter
@AllArgsConstructor
public class SizeRow {
    private final String size;
    private final Integer stock;
}
