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
 * one transfer in each important status.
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

        // COMPLETED: Ahmed sends rent money to Sami
        TransferResponse t1 = service.create(req(1L, 2L, "client-ahmed", "250", "Loyer décembre", TransferType.EXTERNAL_TRANSFER));
        service.validate(t1.id());
        service.execute(t1.id());

        // VALIDATED: ready to be executed
        TransferResponse t2 = service.create(req(3L, 1L, "client-sami", "80", "Remboursement dîner", TransferType.EXTERNAL_TRANSFER));
        service.validate(t2.id());

        // PENDING: just created
        service.create(req(1L, 4L, "client-ahmed", "120", "Épargne", TransferType.INTERNAL_TRANSFER));

        // REJECTED: target account 99 is BLOCKED
        TransferResponse t4 = service.create(req(2L, 99L, "client-sami", "300", "Paiement fournisseur", TransferType.EXTERNAL_TRANSFER));
        service.validate(t4.id());

        // CANCELLED by the client
        TransferResponse t5 = service.create(req(5L, 6L, "client-leila", "50", "Cadeau", TransferType.EXTERNAL_TRANSFER));
        service.cancel(t5.id(), "Client changed their mind");

        log.info("Demo data inserted: {} transfers", repository.count());
    }

    private TransferRequest req(Long src, Long tgt, String client, String amount, String desc, TransferType type) {
        return new TransferRequest(src, tgt, client, new BigDecimal(amount), "TND", desc, type);
    }
}
