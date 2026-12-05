package com.shopflow.backend.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RefreshRequest {
    @NotBlank(message = "Le refresh token est obligatoire")
    @JsonProperty("refresh_token")
    @JsonAlias("refreshToken")
    private String refreshToken;
}
