package com.shopflow.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AddressRequest {
    @Size(max = 60)
    private String label;

    @NotBlank(message = "La rue est obligatoire")
    @Size(max = 200)
    private String street;

    @NotBlank(message = "La ville est obligatoire")
    @Size(max = 100)
    private String city;

    @NotBlank(message = "Le code postal est obligatoire")
    @Size(max = 20)
    private String zipCode;

    @NotBlank(message = "Le pays est obligatoire")
    @Size(max = 100)
    private String country;

    private boolean defaultAddress;
}
