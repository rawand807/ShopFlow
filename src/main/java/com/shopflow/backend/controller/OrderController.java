package com.shopflow.backend.controller;

import com.shopflow.backend.dto.CreateOrderRequest;
import com.shopflow.backend.dto.OrderDto;
import com.shopflow.backend.dto.PageResponse;
import com.shopflow.backend.dto.StatusUpdateRequest;
import com.shopflow.backend.entity.OrderStatus;
import com.shopflow.backend.security.AppUserDetails;
import com.shopflow.backend.service.OrderService;
import com.shopflow.backend.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Commandes")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private static final Sort RECENT = Sort.by(Sort.Direction.DESC, "orderDate");

    private final OrderService orderService;
    private final PaymentService paymentService;

    @Operation(summary = "Passer une commande a partir du panier (verification finale du stock)")
    @PreAuthorize("hasRole('CUSTOMER')")
    @PostMapping
    public ResponseEntity<OrderDto> create(@Valid @RequestBody CreateOrderRequest request,
                                           @AuthenticationPrincipal AppUserDetails me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.create(me.getId(), request.getAddressId()));
    }

    @Operation(summary = "Commandes du client connecte")
    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping("/my")
    public PageResponse<OrderDto> myOrders(@RequestParam(name = "page", defaultValue = "0") int page,
                                           @RequestParam(name = "pageSize", defaultValue = "10") int pageSize,
                                           @AuthenticationPrincipal AppUserDetails me) {
        return orderService.myOrders(me.getId(), PageRequest.of(Math.max(page, 0), Math.min(Math.max(pageSize, 1), 50), RECENT));
    }

    @Operation(summary = "Commandes contenant des produits du vendeur connecte")
    @PreAuthorize("hasRole('SELLER')")
    @GetMapping("/seller")
    public PageResponse<OrderDto> sellerOrders(@RequestParam(name = "page", defaultValue = "0") int page,
                                               @RequestParam(name = "pageSize", defaultValue = "10") int pageSize,
                                               @AuthenticationPrincipal AppUserDetails me) {
        return orderService.sellerOrders(me.getId(), null, PageRequest.of(Math.max(page, 0), Math.min(Math.max(pageSize, 1), 50), RECENT));
    }

    @Operation(summary = "Toutes les commandes (ADMIN), filtre optionnel par statut")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public PageResponse<OrderDto> all(@RequestParam(name = "status", required = false) OrderStatus status,
                                      @RequestParam(name = "page", defaultValue = "0") int page,
                                      @RequestParam(name = "pageSize", defaultValue = "20") int pageSize) {
        return orderService.all(status, PageRequest.of(Math.max(page, 0), Math.min(Math.max(pageSize, 1), 100), RECENT));
    }

    @Operation(summary = "Detail d'une commande (proprietaire, vendeur concerne ou ADMIN)")
    @GetMapping("/{id}")
    public OrderDto get(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me) {
        return orderService.getForActor(id, me.getId(), me.getRole());
    }

    @Operation(summary = "Paiement simule : PENDING -> PAID")
    @PreAuthorize("hasRole('CUSTOMER')")
    @PutMapping("/{id}/pay")
    public OrderDto pay(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me) {
        return paymentService.pay(id, me.getId());
    }

    @Operation(summary = "Mettre a jour le statut (SELLER : PROCESSING/SHIPPED/DELIVERED ; ADMIN : toute transition valide)")
    @PreAuthorize("hasAnyRole('SELLER','ADMIN')")
    @PutMapping("/{id}/status")
    public OrderDto updateStatus(@PathVariable("id") Long id, @Valid @RequestBody StatusUpdateRequest request,
                                 @AuthenticationPrincipal AppUserDetails me) {
        return orderService.updateStatus(id, request.getStatus(), me.getId(), me.getRole());
    }

    @Operation(summary = "Annuler une commande PENDING ou PAID (remise en stock + remboursement simule)")
    @PreAuthorize("hasRole('CUSTOMER')")
    @PutMapping("/{id}/cancel")
    public OrderDto cancel(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me) {
        return orderService.cancel(id, me.getId());
    }
}
