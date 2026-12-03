package com.digibank.kyc.client;

import com.digibank.kyc.exception.UserNotFoundException;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Fabrique de fallback Resilience4j/OpenFeign pour {@link UserClient}.
 * Distingue un utilisateur absent (HTTP 404) d'une indisponibilité réseau ou d'un circuit ouvert.
 */
@Slf4j
@Component
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {

    @Override
    public UserClient create(Throwable cause) {
        return id -> {
            if (cause instanceof FeignException.NotFound) {
                throw new UserNotFoundException(
                        "Utilisateur introuvable dans USER-SERVICE : " + id);
            }

            log.warn("USER-SERVICE indisponible lors de la vérification de l'utilisateur {} (cause : {})",
                    id, cause.getMessage());
            return UserSummaryResponse.fallback(id);
        };
    }
}
