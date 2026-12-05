package com.shopflow.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

    public static final String STRONG_PASSWORD = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^\\w\\s]).{8,}$";
    public static final String PASSWORD_MESSAGE =
            "Le mot de passe doit contenir au moins 8 caractères dont une majuscule, une minuscule, un chiffre et un caractère spécial";

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Email invalide")
    private String email;

    @NotBlank(message = "Le mot de passe est obligatoire")
    @Pattern(regexp = STRONG_PASSWORD, message = PASSWORD_MESSAGE)
    private String password;

    /** Utilise seulement par le formulaire web. */
    private String confirmPassword;

    @NotBlank(message = "Le prénom est obligatoire")
    @Size(max = 80)
    private String firstName;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 80)
    private String lastName;

    /** CUSTOMER (defaut) ou SELLER. ADMIN ne peut pas etre choisi a l'inscription. */
    private String role = "CUSTOMER";

    /** Obligatoire pour un vendeur. */
    @Size(max = 120)
    private String storeName;

    @Size(max = 1000)
    private String storeDescription;

    private String logo;
}
