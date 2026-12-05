package com.shopflow.backend.dto;

import com.shopflow.backend.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {
    private Long id;
    private String email;
    private String firstName;
    private String lastName;
    private String fullName;
    private Role role;
    private boolean active;
    private LocalDateTime createdAt;
    /** Renseigne uniquement pour les vendeurs. */
    private String storeName;
}
