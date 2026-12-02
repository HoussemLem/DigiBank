package com.digibank.loancredit.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "kyc-service", fallback = KycClientFallback.class)
public interface KycClient {

    @GetMapping("/api/kyc/users/{userId}/status")
    KycStatusResponse getKycStatus(@PathVariable("userId") Long userId);
}
