package com.shopflow.backend.service;

import com.shopflow.backend.dto.AuthResponse;
import com.shopflow.backend.dto.LoginRequest;
import com.shopflow.backend.dto.RegisterRequest;
import com.shopflow.backend.dto.UserDto;
import com.shopflow.backend.entity.RefreshToken;
import com.shopflow.backend.entity.Role;
import com.shopflow.backend.entity.SellerProfile;
import com.shopflow.backend.entity.User;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.exception.ConflictException;
import com.shopflow.backend.mapper.UserMapper;
import com.shopflow.backend.repository.RefreshTokenRepository;
import com.shopflow.backend.repository.SellerProfileRepository;
import com.shopflow.backend.repository.UserRepository;
import com.shopflow.backend.security.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;

    /** Inscription d'un client ou d'un vendeur. Le role ADMIN ne peut pas etre demande ici. */
    @Transactional
    public UserDto register(RegisterRequest req) {
        String email = req.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Cet email est déjà utilisé");
        }

        String requested = req.getRole() == null || req.getRole().isBlank() ? "CUSTOMER" : req.getRole().trim().toUpperCase();
        Role role;
        switch (requested) {
            case "CUSTOMER" -> role = Role.CUSTOMER;
            case "SELLER" -> role = Role.SELLER;
            default -> throw new BusinessException("Rôle non autorisé à l'inscription");
        }
        if (role == Role.SELLER && (req.getStoreName() == null || req.getStoreName().isBlank())) {
            throw new BusinessException("Le nom de la boutique est obligatoire pour un vendeur");
        }

        User user = new User();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setFirstName(req.getFirstName().trim());
        user.setLastName(req.getLastName().trim());
        user.setRole(role);
        user.setActive(true);
        user = userRepository.save(user);

        String storeName = null;
        if (role == Role.SELLER) {
            SellerProfile profile = new SellerProfile();
            profile.setUser(user);
            profile.setStoreName(req.getStoreName().trim());
            profile.setDescription(req.getStoreDescription());
            profile.setLogo(req.getLogo());
            sellerProfileRepository.save(profile);
            storeName = profile.getStoreName();
        }
        log.info("Nouvel utilisateur {} ({})", user.getEmail(), role);
        return userMapper.toDto(user, storeName);
    }

    /** Verifie les identifiants (BadCredentials / Disabled sont geres par le handler d'erreurs). */
    @Transactional
    public AuthResponse login(LoginRequest req) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getEmail().trim(), req.getPassword()));
        User user = userRepository.findByEmailIgnoreCase(req.getEmail().trim())
                .orElseThrow(() -> new BadCredentialsException("Identifiants invalides"));
        return issueTokens(user);
    }

    /** Rotation : l'ancien refresh token est revoque et un nouveau couple de tokens est emis. */
    @Transactional
    public AuthResponse refresh(String refreshToken) {
        Claims claims;
        try {
            claims = jwtUtil.parse(refreshToken);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BadCredentialsException("Refresh token invalide ou expiré");
        }
        if (!jwtUtil.isType(claims, JwtUtil.REFRESH)) {
            throw new BadCredentialsException("Ce token n'est pas un refresh token");
        }
        RefreshToken stored = refreshTokenRepository.findByToken(refreshToken)
                .filter(t -> !t.isRevoked() && t.getExpiryDate().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new BadCredentialsException("Refresh token révoqué ou inconnu"));
        User user = stored.getUser();
        if (!user.isActive()) {
            throw new BadCredentialsException("Compte désactivé");
        }
        stored.setRevoked(true);
        return issueTokens(user);
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenRepository.findByToken(refreshToken).ifPresent(t -> t.setRevoked(true));
    }

    private AuthResponse issueTokens(User user) {
        String access = jwtUtil.generateAccessToken(user.getEmail(), user.getRole().name());
        String refresh = jwtUtil.generateRefreshToken(user.getEmail());
        refreshTokenRepository.save(new RefreshToken(refresh, user,
                LocalDateTime.now().plusSeconds(jwtUtil.getRefreshExpirationMs() / 1000)));
        return AuthResponse.builder()
                .accessToken(access)
                .refreshToken(refresh)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getAccessExpirationSeconds())
                .user(userMapper.toDto(user))
                .build();
    }
}
