package com.digibank.kyc.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client OpenFeign pour vérifier l'existence d'un utilisateur auprès de USER-SERVICE.
 * Le circuit breaker Resilience4j et le fallback sont activés via la configuration Spring Cloud.
 */
@FeignClient(name = "USER-SERVICE", fallbackFactory = UserClientFallbackFactory.class,
        configuration = UserClientConfiguration.class)
public interface UserClient {

    /**
     * Récupère les informations d'un utilisateur par son identifiant.
     *
     * @param id identifiant de l'utilisateur
     * @return la réponse utilisateur si disponible
     */
    @GetMapping("/api/users/{id}")
    UserSummaryResponse getUserById(@PathVariable("id") String id);

}
