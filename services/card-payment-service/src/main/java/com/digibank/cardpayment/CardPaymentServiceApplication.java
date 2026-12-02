package com.digibank.cardpayment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class CardPaymentServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CardPaymentServiceApplication.class, args);
    }
}
