package com.digibank.loancredit.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "bank-account-service", fallback = BankAccountClientFallback.class)
public interface BankAccountClient {

    @GetMapping("/api/accounts/{id}/validate")
    AccountValidationResponse validateAccount(@PathVariable("id") Long id);
}
