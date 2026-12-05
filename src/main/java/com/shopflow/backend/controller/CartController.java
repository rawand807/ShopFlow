package com.shopflow.backend.controller;

import com.shopflow.backend.dto.CartDto;
import com.shopflow.backend.dto.CartItemRequest;
import com.shopflow.backend.dto.CouponCodeRequest;
import com.shopflow.backend.dto.QuantityRequest;
import com.shopflow.backend.security.AppUserDetails;
import com.shopflow.backend.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
@Tag(name = "Panier")
@SecurityRequirement(name = "bearerAuth")
public class CartController {

    private final CartService cartService;

    @Operation(summary = "Panier du client connecte (sous-total, remise, livraison, total TTC)")
    @GetMapping
    public CartDto get(@AuthenticationPrincipal AppUserDetails me) {
        return cartService.get(me.getId());
    }

    @Operation(summary = "Ajouter un article (produit + variante) avec verification du stock")
    @PostMapping("/items")
    public CartDto addItem(@Valid @RequestBody CartItemRequest request, @AuthenticationPrincipal AppUserDetails me) {
        return cartService.addItem(me.getId(), request.getProductId(), request.getVariantId(), request.getQuantity());
    }

    @Operation(summary = "Modifier la quantite d'une ligne (0 = retirer)")
    @PutMapping("/items/{itemId}")
    public CartDto updateItem(@PathVariable("itemId") Long itemId, @Valid @RequestBody QuantityRequest request,
                              @AuthenticationPrincipal AppUserDetails me) {
        return cartService.updateItem(me.getId(), itemId, request.getQuantity());
    }

    @Operation(summary = "Retirer une ligne du panier")
    @DeleteMapping("/items/{itemId}")
    public CartDto removeItem(@PathVariable("itemId") Long itemId, @AuthenticationPrincipal AppUserDetails me) {
        return cartService.removeItem(me.getId(), itemId);
    }

    @Operation(summary = "Appliquer un code promo")
    @PostMapping("/coupon")
    public CartDto applyCoupon(@Valid @RequestBody CouponCodeRequest request, @AuthenticationPrincipal AppUserDetails me) {
        return cartService.applyCoupon(me.getId(), request.getCode());
    }

    @Operation(summary = "Retirer le code promo")
    @DeleteMapping("/coupon")
    public CartDto removeCoupon(@AuthenticationPrincipal AppUserDetails me) {
        return cartService.removeCoupon(me.getId());
    }
}
