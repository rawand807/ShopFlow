package com.shopflow.backend.service;

import com.shopflow.backend.dto.SellerProfileDto;
import com.shopflow.backend.dto.SellerProfileRequest;
import com.shopflow.backend.entity.SellerProfile;
import com.shopflow.backend.exception.ResourceNotFoundException;
import com.shopflow.backend.mapper.UserMapper;
import com.shopflow.backend.repository.SellerProfileRepository;
import com.shopflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SellerProfileService {

    private final SellerProfileRepository sellerProfileRepository;
    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public SellerProfileDto get(Long userId) {
        return sellerProfileRepository.findByUserId(userId).map(userMapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("Profil vendeur introuvable"));
    }

    @Transactional
    public SellerProfileDto update(Long userId, SellerProfileRequest req) {
        SellerProfile profile = sellerProfileRepository.findByUserId(userId).orElseGet(() -> {
            SellerProfile p = new SellerProfile();
            p.setUser(userRepository.getReferenceById(userId));
            return p;
        });
        profile.setStoreName(req.getStoreName().trim());
        profile.setDescription(req.getDescription());
        profile.setLogo(req.getLogo());
        return userMapper.toDto(sellerProfileRepository.save(profile));
    }
}
