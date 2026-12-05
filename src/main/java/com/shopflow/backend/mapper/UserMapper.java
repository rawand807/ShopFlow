package com.shopflow.backend.mapper;

import com.shopflow.backend.dto.AddressDto;
import com.shopflow.backend.dto.AddressRequest;
import com.shopflow.backend.dto.SellerProfileDto;
import com.shopflow.backend.dto.UserDto;
import com.shopflow.backend.entity.Address;
import com.shopflow.backend.entity.SellerProfile;
import com.shopflow.backend.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserDto toDto(User user, String storeName) {
        return UserDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .fullName(user.getFullName())
                .role(user.getRole())
                .active(user.isActive())
                .createdAt(user.getCreatedAt())
                .storeName(storeName)
                .build();
    }

    public UserDto toDto(User user) {
        return toDto(user, null);
    }

    public AddressDto toDto(Address a) {
        return AddressDto.builder()
                .id(a.getId())
                .label(a.getLabel())
                .street(a.getStreet())
                .city(a.getCity())
                .zipCode(a.getZipCode())
                .country(a.getCountry())
                .defaultAddress(a.isDefaultAddress())
                .singleLine(a.toSingleLine())
                .build();
    }

    public void copyInto(AddressRequest req, Address address) {
        address.setLabel(req.getLabel());
        address.setStreet(req.getStreet().trim());
        address.setCity(req.getCity().trim());
        address.setZipCode(req.getZipCode().trim());
        address.setCountry(req.getCountry().trim());
    }

    public SellerProfileDto toDto(SellerProfile p) {
        return SellerProfileDto.builder()
                .id(p.getId())
                .userId(p.getUser().getId())
                .storeName(p.getStoreName())
                .description(p.getDescription())
                .logo(p.getLogo())
                .rating(p.getRating())
                .build();
    }
}
