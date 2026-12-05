package com.shopflow.backend.controller;

import com.shopflow.backend.dto.AddressDto;
import com.shopflow.backend.dto.AddressRequest;
import com.shopflow.backend.security.AppUserDetails;
import com.shopflow.backend.service.AddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/addresses")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
@Tag(name = "Adresses")
@SecurityRequirement(name = "bearerAuth")
public class AddressController {

    private final AddressService addressService;

    @Operation(summary = "Mes adresses de livraison")
    @GetMapping
    public List<AddressDto> list(@AuthenticationPrincipal AppUserDetails me) {
        return addressService.list(me.getId());
    }

    @Operation(summary = "Ajouter une adresse")
    @PostMapping
    public ResponseEntity<AddressDto> create(@Valid @RequestBody AddressRequest request, @AuthenticationPrincipal AppUserDetails me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addressService.create(me.getId(), request));
    }

    @Operation(summary = "Modifier une adresse")
    @PutMapping("/{id}")
    public AddressDto update(@PathVariable("id") Long id, @Valid @RequestBody AddressRequest request,
                             @AuthenticationPrincipal AppUserDetails me) {
        return addressService.update(me.getId(), id, request);
    }

    @Operation(summary = "Definir l'adresse principale")
    @PutMapping("/{id}/default")
    public AddressDto setDefault(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me) {
        return addressService.setDefault(me.getId(), id);
    }

    @Operation(summary = "Supprimer une adresse")
    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me) {
        addressService.delete(me.getId(), id);
        return Map.of("message", "Adresse supprimée");
    }
}
