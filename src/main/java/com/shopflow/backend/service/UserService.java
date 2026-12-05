package com.shopflow.backend.service;

import com.shopflow.backend.dto.PageResponse;
import com.shopflow.backend.dto.UserDto;
import com.shopflow.backend.entity.Role;
import com.shopflow.backend.entity.SellerProfile;
import com.shopflow.backend.entity.User;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.exception.ResourceNotFoundException;
import com.shopflow.backend.mapper.UserMapper;
import com.shopflow.backend.repository.SellerProfileRepository;
import com.shopflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final UserMapper userMapper;

    public UserDto get(Long id) {
        User user = findEntity(id);
        String store = sellerProfileRepository.findByUserId(id).map(SellerProfile::getStoreName).orElse(null);
        return userMapper.toDto(user, store);
    }

    public PageResponse<UserDto> list(Pageable pageable) {
        Page<User> page = userRepository.findAll(pageable);
        List<Long> sellerIds = page.getContent().stream()
                .filter(u -> u.getRole() == Role.SELLER).map(User::getId).toList();
        Map<Long, String> stores = sellerIds.isEmpty() ? Map.of()
                : sellerProfileRepository.findByUserIdIn(sellerIds).stream()
                .collect(Collectors.toMap(p -> p.getUser().getId(), SellerProfile::getStoreName, (a, b) -> a));
        return PageResponse.from(page.map(u -> userMapper.toDto(u, stores.get(u.getId()))));
    }

    /** Active ou desactive un compte (ADMIN). Un administrateur ne peut pas se desactiver lui-meme. */
    @Transactional
    public UserDto setActive(Long id, boolean active, Long actorId) {
        User user = findEntity(id);
        if (user.getId().equals(actorId) && !active) {
            throw new BusinessException("Vous ne pouvez pas désactiver votre propre compte");
        }
        user.setActive(active);
        return userMapper.toDto(user);
    }

    private User findEntity(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
    }
}
