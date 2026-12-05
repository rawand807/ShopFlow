package com.shopflow.backend.controller;

import com.shopflow.backend.dto.PageResponse;
import com.shopflow.backend.dto.UserDto;
import com.shopflow.backend.security.AppUserDetails;
import com.shopflow.backend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administration des utilisateurs")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private final UserService userService;

    @Data
    public static class StatusRequest {
        @NotNull
        private Boolean active;
    }

    @Operation(summary = "Liste paginee des utilisateurs")
    @GetMapping
    public PageResponse<UserDto> list(@RequestParam(name = "page", defaultValue = "0") int page,
                                      @RequestParam(name = "pageSize", defaultValue = "20") int pageSize) {
        return userService.list(PageRequest.of(Math.max(page, 0), Math.min(Math.max(pageSize, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @Operation(summary = "Detail d'un utilisateur")
    @GetMapping("/{id}")
    public UserDto get(@PathVariable("id") Long id) {
        return userService.get(id);
    }

    @Operation(summary = "Activer / desactiver un compte")
    @PutMapping("/{id}/status")
    public UserDto setStatus(@PathVariable("id") Long id, @RequestBody StatusRequest request,
                             @AuthenticationPrincipal AppUserDetails me) {
        return userService.setActive(id, Boolean.TRUE.equals(request.getActive()), me.getId());
    }
}
