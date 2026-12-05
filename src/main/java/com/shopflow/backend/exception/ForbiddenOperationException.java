package com.shopflow.backend.exception;

/** L'utilisateur n'a pas le droit d'effectuer cette operation (HTTP 403). */
public class ForbiddenOperationException extends RuntimeException {
    public ForbiddenOperationException(String message) {
        super(message);
    }
}
