package com.shopflow.backend.controller;

import com.shopflow.backend.dto.AuthResponse;
import com.shopflow.backend.dto.ForgotPasswordRequest;
import com.shopflow.backend.dto.LoginRequest;
import com.shopflow.backend.dto.RefreshRequest;
import com.shopflow.backend.dto.RegisterRequest;
import com.shopflow.backend.dto.ResetPasswordRequest;
import com.shopflow.backend.dto.UserDto;
import com.shopflow.backend.service.AuthService;
import com.shopflow.backend.service.PasswordResetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentification")
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    @Operation(summary = "Inscription d'un client ou d'un vendeur (role CUSTOMER ou SELLER)")
    @PostMapping("/register")
    public ResponseEntity<UserDto> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @Operation(summary = "Connexion : renvoie access_token et refresh_token")
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @Operation(summary = "Renouvelle les tokens a partir d'un refresh token valide")
    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.getRefreshToken());
    }

    @Operation(summary = "Deconnexion : invalide le refresh token")
    @PostMapping("/logout")
    public Map<String, String> logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.getRefreshToken());
        return Map.of("message", "Déconnexion effectuée");
    }

    @Operation(summary = "Demande de reinitialisation du mot de passe (le lien est ecrit dans la console du serveur)")
    @PostMapping("/forgot-password")
    public Map<String, String> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordResetService.requestReset(request.getEmail());
        return Map.of("message", "Si un compte existe avec cet email, un lien de réinitialisation a été envoyé");
    }

    @Operation(summary = "Definit un nouveau mot de passe avec le token recu")
    @PostMapping("/reset-password")
    public Map<String, String> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.reset(request.getToken(), request.getNewPassword());
        return Map.of("message", "Mot de passe réinitialisé avec succès");
    }

    @Operation(summary = "Verifie qu'un token de reinitialisation est encore valide")
    @GetMapping("/validate-reset-token")
    public Map<String, Boolean> validateToken(@RequestParam("token") String token) {
        return Map.of("valid", passwordResetService.isValid(token));
    }
}
