package com.shopflow.backend.controller;

import com.shopflow.backend.dto.CouponDto;
import com.shopflow.backend.dto.CouponRequest;
import com.shopflow.backend.service.CouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
@Tag(name = "Coupons")
public class CouponController {

    private final CouponService couponService;

    @Operation(summary = "Verifier la validite d'un code promo")
    @GetMapping("/validate/{code}")
    public CouponDto validate(@PathVariable("code") String code) {
        return couponService.validate(code);
    }

    @Operation(summary = "Lister les coupons (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public List<CouponDto> list() {
        return couponService.list();
    }

    @Operation(summary = "Creer un coupon (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<CouponDto> create(@Valid @RequestBody CouponRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(couponService.create(request));
    }

    @Operation(summary = "Modifier un coupon (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public CouponDto update(@PathVariable("id") Long id, @Valid @RequestBody CouponRequest request) {
        return couponService.update(id, request);
    }

    @Operation(summary = "Supprimer un coupon (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable("id") Long id) {
        couponService.delete(id);
        return Map.of("message", "Coupon supprimé");
    }
}
