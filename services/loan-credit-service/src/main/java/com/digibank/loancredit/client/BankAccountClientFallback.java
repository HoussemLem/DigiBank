package com.digibank.loancredit.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class BankAccountClientFallback implements BankAccountClient {

    private static final Logger log = LoggerFactory.getLogger(BankAccountClientFallback.class);

    @Value("${loan.account.fallback.valid:true}")
    private boolean fallbackValid = true;

    @Override
    public AccountValidationResponse validateAccount(Long id) {
        log.warn("Fallback triggered for BankAccountClient.validateAccount({}) -> valid={}", id, fallbackValid);
        return new AccountValidationResponse(id, "TND", fallbackValid ? "ACTIVE" : "UNAVAILABLE", fallbackValid);
    }
}
