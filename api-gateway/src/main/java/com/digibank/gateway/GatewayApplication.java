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
                .build();
    }
}
