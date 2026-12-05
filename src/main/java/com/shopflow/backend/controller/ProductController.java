package com.shopflow.backend.controller;

import com.shopflow.backend.dto.PageResponse;
import com.shopflow.backend.dto.ProductDetailDto;
import com.shopflow.backend.dto.ProductFilter;
import com.shopflow.backend.dto.ProductRequest;
import com.shopflow.backend.dto.ProductSummaryDto;
import com.shopflow.backend.entity.Role;
import com.shopflow.backend.security.AppUserDetails;
import com.shopflow.backend.service.ProductService;
import com.shopflow.backend.util.CatalogSort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Produits")
public class ProductController {

    private final ProductService productService;

    @Operation(summary = "Catalogue pagine avec filtres (categorie, prix, pointure, note, promo) et tri")
    @GetMapping
    public PageResponse<ProductSummaryDto> list(
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "category", required = false) Long category,
            @RequestParam(name = "minPrice", required = false) BigDecimal minPrice,
            @RequestParam(name = "maxPrice", required = false) BigDecimal maxPrice,
            @RequestParam(name = "minRating", required = false) Double minRating,
            @RequestParam(name = "size", required = false) String size,
            @RequestParam(name = "seller", required = false) Long seller,
            @RequestParam(name = "promo", required = false) Boolean promo,
            @RequestParam(name = "sort", defaultValue = "newest") String sort,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "pageSize", defaultValue = "12") int pageSize) {
        ProductFilter f = new ProductFilter();
        f.setQ(q);
        f.setMinPrice(minPrice);
        f.setMaxPrice(maxPrice);
        f.setMinRating(minRating);
        f.setSize(size);
        f.setSellerId(seller);
        f.setOnSale(promo);
        return productService.search(f, category, PageRequest.of(Math.max(page, 0), clamp(pageSize), CatalogSort.of(sort)));
    }

    @Operation(summary = "Recherche plein texte (nom, description, categorie)")
    @GetMapping("/search")
    public PageResponse<ProductSummaryDto> search(
            @RequestParam("q") String q,
            @RequestParam(name = "sort", defaultValue = "popular") String sort,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "pageSize", defaultValue = "12") int pageSize) {
        ProductFilter f = new ProductFilter();
        f.setQ(q);
        return productService.search(f, null, PageRequest.of(Math.max(page, 0), clamp(pageSize), CatalogSort.of(sort)));
    }

    @Operation(summary = "Top 10 des meilleures ventes")
    @GetMapping("/top-selling")
    public List<ProductSummaryDto> topSelling() {
        return productService.topSelling(10);
    }

    @Operation(summary = "Detail d'un produit : variantes, avis approuves et note moyenne")
    @GetMapping("/{id}")
    public ProductDetailDto get(@PathVariable("id") Long id) {
        return productService.getPublic(id);
    }

    @Operation(summary = "Creer un produit (SELLER/ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('SELLER','ADMIN')")
    @PostMapping
    public ResponseEntity<ProductDetailDto> create(@Valid @RequestBody ProductRequest request,
                                                   @AuthenticationPrincipal AppUserDetails me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(request, me.getId()));
    }

    @Operation(summary = "Modifier un produit (son vendeur ou ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('SELLER','ADMIN')")
    @PutMapping("/{id}")
    public ProductDetailDto update(@PathVariable("id") Long id, @Valid @RequestBody ProductRequest request,
                                   @AuthenticationPrincipal AppUserDetails me) {
        return productService.update(id, request, me.getId(), me.getRole() == Role.ADMIN);
    }

    @Operation(summary = "Desactiver un produit (suppression logique)", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('SELLER','ADMIN')")
    @DeleteMapping("/{id}")
    public Map<String, String> deactivate(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me) {
        productService.setActive(id, false, me.getId(), me.getRole() == Role.ADMIN);
        return Map.of("message", "Produit désactivé");
    }

    private int clamp(int size) {
        return Math.min(Math.max(size, 1), 50);
    }
}
