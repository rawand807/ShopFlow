package com.shopflow.backend.web;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.validation.BindingResult;

/** Petites aides partagees par les controleurs web. */
final class WebSupport {

    private WebSupport() {
    }

    static PageRequest page(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(page, 0), size, sort);
    }

    /** Premier message d'erreur de validation, pour l'afficher dans un bandeau. */
    static String firstError(BindingResult br) {
        return br.getAllErrors().isEmpty() ? "Données invalides" : br.getAllErrors().get(0).getDefaultMessage();
    }
}
