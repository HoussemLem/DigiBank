package com.digibank.kyc.exception;

import java.time.LocalDateTime;

/**
 * Structure JSON uniforme retournée par l'API en cas d'erreur.
 */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path
) {
}
