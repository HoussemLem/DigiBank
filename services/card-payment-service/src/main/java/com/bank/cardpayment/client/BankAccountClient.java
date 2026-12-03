package com.bank.cardpayment.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "${app.bank-account.service-name:bank-account-service}")
public interface BankAccountClient {

    @GetMapping("/api/accounts/{id}/validate")
    AccountValidationDto validate(@PathVariable("id") Long id);

    @PostMapping("/api/accounts/{id}/reserve")
    void reserve(@PathVariable("id") Long id, @RequestBody ReserveFundsRequest request);

    @PostMapping("/api/reservations/{reference}/capture")
    void capture(@PathVariable("reference") String reference);

    @PostMapping("/api/reservations/{reference}/release")
    void release(@PathVariable("reference") String reference);
}
