package com.digibank.transaction.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import com.digibank.transaction.dto.TransferRequest;
import com.digibank.transaction.dto.TransferResponse;
import com.digibank.transaction.domain.enums.TransferType;
import com.digibank.transaction.repository.TransferRepository;
import com.digibank.transaction.service.ITransferService;

import java.math.BigDecimal;

/**
 * Test data for the demo: inserted only when the table is empty,
 * one transfer in each important status. Safe even when bank-account-service
 * is not yet reachable at boot time.
 * Disable with app.seed.enabled=false.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private final TransferRepository repository;
    private final ITransferService service;

    @Override
    public void run(String... args) {
        if (repository.count() > 0) return;

        // 1. Transfer between demo accounts 1 -> 2
        TransferResponse t1 = service.create(req(1L, 2L, "client-ahmed", "250", "Loyer décembre", TransferType.EXTERNAL_TRANSFER));
        tryValidateAndExecute(t1.id(), true);

        // 2. Transfer between demo accounts 3 -> 1
        TransferResponse t2 = service.create(req(3L, 1L, "client-sami", "80", "Remboursement dîner", TransferType.EXTERNAL_TRANSFER));
        tryValidateAndExecute(t2.id(), false);

        // 3. PENDING: just created
        service.create(req(1L, 4L, "client-ahmed", "120", "Épargne", TransferType.INTERNAL_TRANSFER));

        // 4. Transfer toward account 99 (non-existent / blocked)
        TransferResponse t4 = service.create(req(2L, 99L, "client-sami", "300", "Paiement fournisseur", TransferType.EXTERNAL_TRANSFER));
        tryValidateAndExecute(t4.id(), false);

        // 5. CANCELLED by the client
        TransferResponse t5 = service.create(req(5L, 6L, "client-leila", "50", "Cadeau", TransferType.EXTERNAL_TRANSFER));
        service.cancel(t5.id(), "Client changed their mind");

        log.info("Demo data inserted: {} transfers", repository.count());
    }

    private void tryValidateAndExecute(Long id, boolean executeAfterValidate) {
        try {
            TransferResponse validated = service.validate(id);
            if (executeAfterValidate && validated.status().name().equals("VALIDATED")) {
                service.execute(id);
            }
        } catch (Exception e) {
            log.warn("Demo transfer {} left in PENDING during startup (bank-account-service not ready yet: {})",
                    id, e.getMessage());
        }
    }

    private TransferRequest req(Long src, Long tgt, String client, String amount, String desc, TransferType type) {
        return new TransferRequest(src, tgt, client, new BigDecimal(amount), "TND", desc, type);
    }
}
