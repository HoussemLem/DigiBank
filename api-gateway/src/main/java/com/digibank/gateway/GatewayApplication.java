package com.digibank.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }


    @Bean
    public RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("user-service", r -> r
                        .path("/api/users/**")
                        .uri("lb://user-service"))
                .route("kyc-service", r -> r
                        .path("/api/kyc/**")
                        .uri("lb://kyc-service"))
                .route("bank-account-service", r -> r
                        .path("/api/accounts/**", "/api/reservations/**")
                        .uri("lb://bank-account-service"))
                .route("transaction-service", r -> r
                        .path("/api/transactions/**")
                        .uri("lb://transaction-service"))
                .route("card-payment-service", r -> r
                        .path("/api/cards/**", "/api/payments/**", "/api/card-types/**")
                        .uri("lb://card-payment-service"))
                .route("loan-credit-service", r -> r
                        .path("/api/loans/**")
                        .uri("lb://loan-credit-service"))
                .route("notification-alert-service", r -> r
                        .path("/api/notifications/**", "/api/alerts/**")
                        .uri("lb://notification-alert-service"))
                .route("ai-assistant-service", r -> r
                        .path("/api/assistant/**")
                        .uri("lb://ai-assistant-service"))
                .route("user-service-openapi", r -> r.path("/v3/api-docs/user-service")
                        .filters(f -> f.rewritePath("/v3/api-docs/user-service", "/v3/api-docs"))
                        .uri("lb://user-service"))
                .route("kyc-service-openapi", r -> r.path("/v3/api-docs/kyc-service")
                        .filters(f -> f.rewritePath("/v3/api-docs/kyc-service", "/v3/api-docs"))
                        .uri("lb://kyc-service"))
                .route("bank-account-service-openapi", r -> r.path("/v3/api-docs/bank-account-service")
                        .filters(f -> f.rewritePath("/v3/api-docs/bank-account-service", "/v3/api-docs"))
                        .uri("lb://bank-account-service"))
                .route("transaction-service-openapi", r -> r.path("/v3/api-docs/transaction-service")
                        .filters(f -> f.rewritePath("/v3/api-docs/transaction-service", "/v3/api-docs"))
                        .uri("lb://transaction-service"))
                .route("card-payment-service-openapi", r -> r.path("/v3/api-docs/card-payment-service")
                        .filters(f -> f.rewritePath("/v3/api-docs/card-payment-service", "/v3/api-docs"))
                        .uri("lb://card-payment-service"))
                .route("loan-credit-service-openapi", r -> r.path("/v3/api-docs/loan-credit-service")
                        .filters(f -> f.rewritePath("/v3/api-docs/loan-credit-service", "/v3/api-docs"))
                        .uri("lb://loan-credit-service"))
                .route("notification-alert-service-openapi", r -> r.path("/v3/api-docs/notification-alert-service")
                        .filters(f -> f.rewritePath("/v3/api-docs/notification-alert-service", "/v3/api-docs"))
                        .uri("lb://notification-alert-service"))
                .route("ai-assistant-service-openapi", r -> r.path("/v3/api-docs/ai-assistant-service")
                        .filters(f -> f.rewritePath("/v3/api-docs/ai-assistant-service", "/v3/api-docs"))
                        .uri("lb://ai-assistant-service"))
                .build();
    }
}
