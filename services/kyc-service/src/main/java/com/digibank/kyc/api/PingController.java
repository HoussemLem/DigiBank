package com.digibank.kyc.api;

import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Temporary endpoint to check the wiring (gateway -> service -> JWT). Delete once real endpoints exist. */
@RestController
@RequestMapping("/api/kyc")
public class PingController {

    @GetMapping("/ping")
    public Map<String, Object> ping(Authentication auth) {
        return Map.of(
                "service", "kyc-service",
                "user", auth.getName(),
                "roles", auth.getAuthorities().stream().map(Object::toString).toList());
    }
}
