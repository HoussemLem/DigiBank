package com.digibank.gateway;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class GatewayWebClientConfiguration {

    @Bean
    @LoadBalanced
    WebClient.Builder gatewayWebClientBuilder() {
        return WebClient.builder();
    }
}
