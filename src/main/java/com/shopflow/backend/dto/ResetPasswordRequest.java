package com.shopflow.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class ResetPasswordRequest {
    @NotBlank(message = "Le token est obligatoire")
    private String token;

    @NotBlank(message = "Le nouveau mot de passe est obligatoire")
    @Pattern(regexp = RegisterRequest.STRONG_PASSWORD, message = RegisterRequest.PASSWORD_MESSAGE)
    private String newPassword;

    /** Utilise seulement par le formulaire web. */
    private String confirmPassword;
}
