package com.shopflow.backend.controller;

import com.shopflow.backend.dto.AdminDashboardDto;
import com.shopflow.backend.dto.CustomerDashboardDto;
import com.shopflow.backend.dto.SellerDashboardDto;
import com.shopflow.backend.security.AppUserDetails;
import com.shopflow.backend.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Tableaux de bord")
@SecurityRequirement(name = "bearerAuth")
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "Statistiques globales : chiffre d'affaires, top produits, top vendeurs, commandes recentes")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin")
    public AdminDashboardDto admin() {
        return dashboardService.admin();
    }

    @Operation(summary = "Revenus, commandes a traiter et alertes de stock faible du vendeur connecte")
    @PreAuthorize("hasRole('SELLER')")
    @GetMapping("/seller")
    public SellerDashboardDto seller(@AuthenticationPrincipal AppUserDetails me) {
        return dashboardService.seller(me.getId());
    }

    @Operation(summary = "Commandes en cours et derniers avis du client connecte")
    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping("/customer")
    public CustomerDashboardDto customer(@AuthenticationPrincipal AppUserDetails me) {
        return dashboardService.customer(me.getId());
    }
}
