package com.shopflow.backend.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Envoi d'email simule : le message est ecrit dans la console du serveur. */
@Slf4j
@Service
public class EmailService {

    public void sendPasswordResetEmail(String to, String resetLink) {
        log.info("=== EMAIL SIMULE ===");
        log.info("A : {}", to);
        log.info("Réinitialisation du mot de passe : {}", resetLink);
    }
}
