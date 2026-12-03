package tn.esprit.bankaccount.job;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tn.esprit.bankaccount.service.AccountOperationsService;

/** Releases reservations whose expiresAt has passed, one transaction per reservation. */
@Component
@RequiredArgsConstructor
@Slf4j
public class ReservationExpiryJob {

    private final AccountOperationsService operations;

    @Scheduled(fixedDelayString = "${app.reservation.expiry-check-ms:60000}")
    public void releaseExpiredReservations() {
        List<String> references = operations.findExpiredReservationReferences();
        for (String reference : references) {
            try {
                operations.releaseFunds(reference);
                log.info("Expired reservation '{}' released", reference);
            } catch (RuntimeException e) {
                log.warn("Could not release expired reservation '{}': {}", reference, e.getMessage());
            }
        }
    }
}
