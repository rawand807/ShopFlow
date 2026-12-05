package com.shopflow.backend.service;

import com.shopflow.backend.dto.AddressDto;
import com.shopflow.backend.dto.AddressRequest;
import com.shopflow.backend.entity.Address;
import com.shopflow.backend.exception.ResourceNotFoundException;
import com.shopflow.backend.mapper.UserMapper;
import com.shopflow.backend.repository.AddressRepository;
import com.shopflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Adresses de livraison multiples par client, dont une adresse principale. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final UserMapper mapper;

    public List<AddressDto> list(Long userId) {
        return addressRepository.findByUserIdOrderByDefaultAddressDescIdAsc(userId).stream().map(mapper::toDto).toList();
    }

    @Transactional
    public AddressDto create(Long userId, AddressRequest req) {
        Address address = new Address();
        address.setUser(userRepository.getReferenceById(userId));
        mapper.copyInto(req, address);
        // La premiere adresse d'un client devient automatiquement l'adresse principale.
        boolean makeDefault = req.isDefaultAddress() || addressRepository.countByUserId(userId) == 0;
        if (makeDefault) {
            unsetDefault(userId);
        }
        address.setDefaultAddress(makeDefault);
        return mapper.toDto(addressRepository.save(address));
    }

    @Transactional
    public AddressDto update(Long userId, Long id, AddressRequest req) {
        Address address = owned(userId, id);
        mapper.copyInto(req, address);
        if (req.isDefaultAddress() && !address.isDefaultAddress()) {
            unsetDefault(userId);
            address.setDefaultAddress(true);
        }
        return mapper.toDto(address);
    }

    @Transactional
    public AddressDto setDefault(Long userId, Long id) {
        Address address = owned(userId, id);
        unsetDefault(userId);
        address.setDefaultAddress(true);
        return mapper.toDto(address);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Address address = owned(userId, id);
        boolean wasDefault = address.isDefaultAddress();
        addressRepository.delete(address);
        addressRepository.flush();
        if (wasDefault) {
            addressRepository.findByUserIdOrderByDefaultAddressDescIdAsc(userId).stream().findFirst()
                    .ifPresent(a -> a.setDefaultAddress(true));
        }
    }

    private Address owned(Long userId, Long id) {
        return addressRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Adresse introuvable"));
    }

    private void unsetDefault(Long userId) {
        addressRepository.findByUserIdAndDefaultAddressTrue(userId).ifPresent(a -> a.setDefaultAddress(false));
        addressRepository.flush();
    }
}
