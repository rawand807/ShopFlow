package com.shopflow.backend.exception;

/** Conflit avec l'etat actuel des donnees (HTTP 409) : doublon, stock modifie en parallele... */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
