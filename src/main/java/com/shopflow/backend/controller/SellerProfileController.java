package com.shopflow.backend.controller;

import com.shopflow.backend.dto.SellerProfileDto;
import com.shopflow.backend.dto.SellerProfileRequest;
import com.shopflow.backend.security.AppUserDetails;
import com.shopflow.backend.service.SellerProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/seller/profile")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SELLER')")
@Tag(name = "Profil vendeur")
@SecurityRequirement(name = "bearerAuth")
public class SellerProfileController {

    private final SellerProfileService sellerProfileService;

    @Operation(summary = "Profil de ma boutique")
    @GetMapping
    public SellerProfileDto get(@AuthenticationPrincipal AppUserDetails me) {
        return sellerProfileService.get(me.getId());
    }

    @Operation(summary = "Modifier ma boutique (nom, description, logo)")
    @PutMapping
    public SellerProfileDto update(@Valid @RequestBody SellerProfileRequest request, @AuthenticationPrincipal AppUserDetails me) {
        return sellerProfileService.update(me.getId(), request);
    }
}
