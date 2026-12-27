package com.bank.cardpayment.service;

import com.bank.cardpayment.client.AccountValidationDto;
import com.bank.cardpayment.client.BankAccountClient;
import com.bank.cardpayment.client.ReserveFundsRequest;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
@RequiredArgsConstructor
public class BankAccountGateway {

    private final BankAccountClient client;

    @Value("${app.bank-account.enabled:true}")
    private boolean enabled;

    public void assertAccountValid(Long accountId) {
        if (!enabled) {
            return;
        }
        try {
            AccountValidationDto validation = client.validate(accountId);
            if (validation == null || !validation.active()) {
                String status = validation != null ? validation.status() : "UNKNOWN";
                throw new IllegalStateException("Compte bancaire " + accountId + " inactif (statut: " + status + ")");
            }
        } catch (FeignException.NotFound e) {
            throw new IllegalStateException("Compte bancaire introuvable : " + accountId);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Bank Account service unreachable during card validation for account {}: {}",
                    accountId, e.getMessage());
            throw new IllegalStateException("Service Bank Account indisponible pour valider le compte " + accountId);
        }
    }

    public void reserveFunds(Long accountId, BigDecimal amount, String reference, String currency) {
        if (!enabled) {
            return;
        }
        try {
            client.reserve(accountId, new ReserveFundsRequest(amount, reference, currency, 30));
        } catch (FeignException e) {
            log.warn("Reservation failed on account {} (ref={}): status={}", accountId, reference, e.status());
            throw new IllegalStateException("Réservation des fonds refusée sur le compte " + accountId
                    + " (solde insuffisant, devise incorrecte ou compte inactif)");
        } catch (Exception e) {
            log.warn("Bank Account service unreachable while reserving funds on account {}: {}",
                    accountId, e.getMessage());
            throw new IllegalStateException("Service Bank Account indisponible pour réserver les fonds");
        }
    }

    public void captureFunds(String reference) {
        if (!enabled) {
            return;
        }
        try {
            client.capture(reference);
        } catch (FeignException.NotFound e) {
            log.warn("No reservation found in Bank Account for reference '{}'", reference);
        } catch (FeignException e) {
            throw new IllegalStateException("Capture bancaire impossible pour la référence " + reference);
        } catch (Exception e) {
            log.warn("Bank Account service unreachable while capturing '{}': {}", reference, e.getMessage());
        }
    }

    public void releaseFunds(String reference) {
        if (!enabled) {
            return;
        }
        try {
            client.release(reference);
        } catch (FeignException.NotFound e) {
            log.debug("No reservation to release for reference '{}'", reference);
        } catch (Exception e) {
            log.warn("Bank Account release skipped for '{}': {}", reference, e.getMessage());
        }
    }
}
