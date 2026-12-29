package com.digibank.transaction.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.digibank.transaction.client.AccountDto;
import com.digibank.transaction.client.BankAccountClient;
import com.digibank.transaction.client.MovementRequest;
import com.digibank.transaction.exception.BankAccountUnavailableException;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Single entry point to the Bank Account service.
 * - app.bank-account.enabled=true  : real OpenFeign calls (through Eureka).
 * - app.bank-account.enabled=false : simulation, so the Transfer service can be demonstrated
 *   before Bank Account is ready. Simulated accounts: every id is ACTIVE with 10 000 TND,
 *   except id 99 (BLOCKED) and id 404 (does not exist).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BankAccountGateway {

    static final long SIMULATED_BLOCKED_ACCOUNT = 99L;
    static final long SIMULATED_MISSING_ACCOUNT = 404L;
    static final BigDecimal SIMULATED_BALANCE = new BigDecimal("10000");

    private final BankAccountClient client;

    @Value("${app.bank-account.enabled:false}")
    private boolean enabled;

    public boolean isEnabled() {
        return enabled;
    }

    /** Returns the account, or empty if it does not exist. */
    public Optional<AccountDto> findAccount(Long accountId) {
        if (!enabled) {
            if (accountId == SIMULATED_MISSING_ACCOUNT) return Optional.empty();
            String status = accountId == SIMULATED_BLOCKED_ACCOUNT ? "BLOCKED" : "ACTIVE";
            return Optional.of(new AccountDto(accountId, SIMULATED_BALANCE, status));
        }
        try {
            return Optional.ofNullable(client.getAccount(accountId));
        } catch (FeignException.NotFound e) {
            return Optional.empty();
        } catch (Exception e) {
            log.error("Bank Account unreachable while reading account {}", accountId, e);
            throw new BankAccountUnavailableException("Bank Account service is unavailable, please retry later");
        }
    }

    /** Resolves a recipient's public bank account number to an internal ID inside the service boundary. */
    public Optional<AccountDto> findAccountByNumber(String accountNumber) {
        if (!enabled) {
            throw new BankAccountUnavailableException("Recipient account lookup is temporarily unavailable");
        }
        try {
            return Optional.ofNullable(client.getAccountByNumber(accountNumber));
        } catch (FeignException.NotFound e) {
            return Optional.empty();
        } catch (Exception e) {
            log.error("Bank Account unreachable while looking up a recipient account", e);
            throw new BankAccountUnavailableException("Recipient account lookup is temporarily unavailable");
        }
    }

    public void debit(Long accountId, BigDecimal amount, String reference) {
        if (!enabled) {
            log.info("[SIMULATION] debit {} from account {} (ref {})", amount, accountId, reference);
            return;
        }
        client.debit(accountId, new MovementRequest(amount, reference, "Transfer " + reference));
    }

    public void credit(Long accountId, BigDecimal amount, String reference) {
        if (!enabled) {
            log.info("[SIMULATION] credit {} to account {} (ref {})", amount, accountId, reference);
            return;
        }
        client.credit(accountId, new MovementRequest(amount, reference, "Transfer " + reference));
    }
}
