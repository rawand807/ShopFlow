package com.shopflow.backend.service;

import com.shopflow.backend.config.ShopFlowProperties;
import com.shopflow.backend.entity.PasswordResetToken;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.repository.PasswordResetTokenRepository;
import com.shopflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final ShopFlowProperties props;

    /**
     * Cree un token valable 1 h et "envoie" le lien. Ne revele jamais si l'email existe
     * (evite l'enumeration de comptes) : l'appelant affiche toujours le meme message.
     */
    @Transactional
    public void requestReset(String email) {
        userRepository.findByEmailIgnoreCase(email.trim()).ifPresent(user -> {
            tokenRepository.deleteByUserId(user.getId());
            tokenRepository.flush();
            String value = UUID.randomUUID().toString();
            tokenRepository.save(new PasswordResetToken(value, user, LocalDateTime.now().plusHours(1)));
            emailService.sendPasswordResetEmail(user.getEmail(), props.getBaseUrl() + "/reset-password?token=" + value);
        });
    }

    @Transactional
    public void reset(String token, String newPassword) {
        PasswordResetToken t = tokenRepository.findByToken(token)
                .orElseThrow(() -> new BusinessException("Lien de réinitialisation invalide"));
        if (t.isUsed() || t.isExpired()) {
            throw new BusinessException("Ce lien a expiré ou a déjà été utilisé");
        }
        t.getUser().setPassword(passwordEncoder.encode(newPassword));
        t.setUsed(true);
    }

    @Transactional(readOnly = true)
    public boolean isValid(String token) {
        return tokenRepository.findByToken(token).map(t -> !t.isUsed() && !t.isExpired()).orElse(false);
    }
}
