package com.digibank.transaction.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/**
 * OpenFeign client to the Bank Account microservice, resolved through Eureka.
 * Contract to agree on with the Bank Account developer:
 *   GET  /api/accounts/{id}          -> AccountDto
 *   POST /api/accounts/{id}/debit    <- MovementRequest
 *   POST /api/accounts/{id}/credit   <- MovementRequest
 */
@FeignClient(name = "${app.bank-account.service-name:bank-account-service}")
public interface BankAccountClient {

    @GetMapping("/api/accounts/{id}")
    AccountDto getAccount(@PathVariable("id") Long id);

    @GetMapping("/api/accounts/number/{accountNumber}")
    AccountDto getAccountByNumber(@PathVariable("accountNumber") String accountNumber);

    @PostMapping("/api/accounts/{id}/debit")
    void debit(@PathVariable("id") Long id, @RequestBody MovementRequest request);

    @PostMapping("/api/accounts/{id}/credit")
    void credit(@PathVariable("id") Long id, @RequestBody MovementRequest request);
}
