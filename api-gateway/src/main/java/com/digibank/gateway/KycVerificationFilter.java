package com.digibank.gateway;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Map;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

/** Requires verified identity before a client can create or change banking products. */
@Component
public class KycVerificationFilter implements GlobalFilter, Ordered {

    private final WebClient.Builder webClientBuilder;

    public KycVerificationFilter(WebClient.Builder webClientBuilder) {
        this.webClientBuilder = webClientBuilder;
    }

    @Override
    public int getOrder() {
        return -10;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!requiresVerifiedKyc(exchange.getRequest().getMethod(), exchange.getRequest().getPath().value())) {
            return chain.filter(exchange);
        }

        return exchange.getPrincipal()
                .ofType(JwtAuthenticationToken.class)
                .flatMap(authentication -> {
                    if (!isClient(authentication)) {
                        return chain.filter(exchange);
                    }

                    String userId = authentication.getToken().getSubject();
                    String authorization = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
                    if (userId == null || authorization == null) {
                        return respond(exchange, HttpStatus.UNAUTHORIZED,
                                "A signed-in customer identity is required.");
                    }

                    return checkKyc(userId, authorization)
                            .flatMap(result -> switch (result) {
                                case VERIFIED -> chain.filter(exchange);
                                case NOT_VERIFIED -> respond(exchange, HttpStatus.FORBIDDEN,
                                        "Complete identity verification before using this banking service.");
                                case UNAVAILABLE -> respond(exchange, HttpStatus.SERVICE_UNAVAILABLE,
                                        "Identity verification is temporarily unavailable. Please try again shortly.");
                            });
                });
    }

    private Mono<KycDecision> checkKyc(String userId, String authorization) {
        return webClientBuilder.build()
                .get()
                .uri("http://kyc-service/api/kyc/users/{userId}/status", userId)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> "VERIFIED".equalsIgnoreCase(String.valueOf(response.get("status")))
                        ? KycDecision.VERIFIED : KycDecision.NOT_VERIFIED)
                .onErrorResume(WebClientResponseException.NotFound.class,
                        ignored -> Mono.just(KycDecision.NOT_VERIFIED))
                .onErrorResume(ignored -> Mono.just(KycDecision.UNAVAILABLE));
    }

    private boolean isClient(JwtAuthenticationToken authentication) {
        Map<String, Object> realmAccess = authentication.getToken().getClaimAsMap("realm_access");
        if (realmAccess == null || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
            return false;
        }
        return roles.contains("CLIENT");
    }

    private boolean requiresVerifiedKyc(HttpMethod method, String path) {
        if (method == null || !(HttpMethod.POST.equals(method) || HttpMethod.PUT.equals(method)
                || HttpMethod.PATCH.equals(method) || HttpMethod.DELETE.equals(method))) {
            return false;
        }
        return path.equals("/api/accounts") || path.startsWith("/api/accounts/")
                || path.startsWith("/api/reservations/")
                || path.equals("/api/transactions") || path.startsWith("/api/transactions/")
                || path.equals("/api/cards") || path.startsWith("/api/cards/")
                || path.equals("/api/payments") || path.startsWith("/api/payments/")
                || path.equals("/api/loans/applications") || path.startsWith("/api/loans/applications/");
    }

    private Mono<Void> respond(ServerWebExchange exchange, HttpStatus status, String message) {
        var response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] body = ("{\"message\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
    }

    private enum KycDecision { VERIFIED, NOT_VERIFIED, UNAVAILABLE }
}
