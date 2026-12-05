package com.shopflow.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddressDto {
    private Long id;
    private String label;
    private String street;
    private String city;
    private String zipCode;
    private String country;
    private boolean defaultAddress;
    private String singleLine;
}
