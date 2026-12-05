package com.shopflow.backend.controller;

import com.shopflow.backend.dto.PageResponse;
import com.shopflow.backend.dto.ReviewDto;
import com.shopflow.backend.dto.ReviewRequest;
import com.shopflow.backend.security.AppUserDetails;
import com.shopflow.backend.service.ReviewService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
@Tag(name = "Avis")
public class ReviewController {

    private static final Sort RECENT = Sort.by(Sort.Direction.DESC, "createdAt");

    private final ReviewService reviewService;

    @Operation(summary = "Poster un avis (CUSTOMER, achat verifie). L'avis est visible apres moderation.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasRole('CUSTOMER')")
    @PostMapping
    public ResponseEntity<ReviewDto> add(@Valid @RequestBody ReviewRequest request, @AuthenticationPrincipal AppUserDetails me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.add(me.getId(), request));
    }

    @Operation(summary = "Avis approuves d'un produit")
    @GetMapping("/product/{productId}")
    public PageResponse<ReviewDto> forProduct(@PathVariable("productId") Long productId,
                                              @RequestParam(name = "page", defaultValue = "0") int page,
                                              @RequestParam(name = "pageSize", defaultValue = "10") int pageSize) {
        return reviewService.forProduct(productId, PageRequest.of(Math.max(page, 0), Math.min(Math.max(pageSize, 1), 50), RECENT));
    }

    @Operation(summary = "Avis en attente de moderation (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/pending")
    public PageResponse<ReviewDto> pending(@RequestParam(name = "page", defaultValue = "0") int page,
                                           @RequestParam(name = "pageSize", defaultValue = "20") int pageSize) {
        return reviewService.pending(PageRequest.of(Math.max(page, 0), Math.min(Math.max(pageSize, 1), 100), RECENT));
    }

    @Operation(summary = "Approuver un avis (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}/approve")
    public ReviewDto approve(@PathVariable("id") Long id) {
        return reviewService.approve(id);
    }

    @Operation(summary = "Supprimer un avis (ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable("id") Long id) {
        reviewService.delete(id);
        return Map.of("message", "Avis supprimé");
    }
}
