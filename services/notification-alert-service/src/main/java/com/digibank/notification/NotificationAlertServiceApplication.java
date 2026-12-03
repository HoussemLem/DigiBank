package com.digibank.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class NotificationAlertServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(NotificationAlertServiceApplication.class, args);
    }
}
