package com.digibank.kyc.client;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import feign.RequestInterceptor;

/** Forwards the caller's signed identity token to the user service. */
@Configuration
public class UserClientConfiguration {

    @Bean
    RequestInterceptor forwardBearerToken() {
        return request -> {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
                request.header("Authorization", "Bearer " + jwt.getTokenValue());
            }
        };
    }
}
