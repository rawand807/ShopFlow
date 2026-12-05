package com.shopflow.backend.dto;

import com.shopflow.backend.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StatusUpdateRequest {
    @NotNull(message = "Le statut est obligatoire")
    private OrderStatus status;
}
