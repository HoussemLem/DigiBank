package tn.esprit.bankaccount.config;

import java.math.BigDecimal;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tn.esprit.bankaccount.entity.AccountStatusHistory;
import tn.esprit.bankaccount.entity.BankAccount;
import tn.esprit.bankaccount.entity.LedgerEntry;
import tn.esprit.bankaccount.enums.AccountStatus;
import tn.esprit.bankaccount.enums.AccountType;
import tn.esprit.bankaccount.enums.EntryType;
import tn.esprit.bankaccount.repository.AccountStatusHistoryRepository;
import tn.esprit.bankaccount.repository.BankAccountRepository;
import tn.esprit.bankaccount.repository.LedgerEntryRepository;
import tn.esprit.bankaccount.security.CurrentUser;
import tn.esprit.bankaccount.service.AccountNumberGenerator;

/**
 * Seeds initial demo accounts when bank_accounts is empty so transaction, card-payment
 * and loan-credit services have live accounts to interact with right away.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private final BankAccountRepository accounts;
    private final LedgerEntryRepository ledger;
    private final AccountStatusHistoryRepository history;
    private final AccountNumberGenerator numberGenerator;

    @Override
    @Transactional
    public void run(String... args) {
        if (accounts.count() > 0) {
            return;
        }
        seed(1L, AccountType.CURRENT, "TND", new BigDecimal("10000.0000"));
        seed(2L, AccountType.CURRENT, "TND", new BigDecimal("5000.0000"));
        seed(1L, AccountType.SAVINGS, "TND", new BigDecimal("15000.0000"));
        seed(3L, AccountType.CURRENT, "EUR", new BigDecimal("3000.0000"));
        log.info("Demo bank accounts seeded ({} accounts)", accounts.count());
    }

    private void seed(Long ownerId, AccountType type, String currency, BigDecimal initialDeposit) {
        String number;
        do {
            number = numberGenerator.next();
        } while (accounts.existsByAccountNumber(number));

        BankAccount account = accounts.save(BankAccount.create(number, ownerId, type, currency));
        history.save(AccountStatusHistory.of(account, null, AccountStatus.ACTIVE, "DEMO_SEED", CurrentUser.SYSTEM_ID));
        if (initialDeposit.signum() > 0) {
            account.credit(initialDeposit);
            ledger.save(LedgerEntry.of(account, "SEED-" + number, EntryType.CREDIT, initialDeposit));
        }
    }
}
