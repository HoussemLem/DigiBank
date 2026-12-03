package tn.esprit.bankaccount.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tn.esprit.bankaccount.enums.AccountStatus;
import tn.esprit.bankaccount.enums.AccountType;
import tn.esprit.bankaccount.exception.BusinessRuleException;
import tn.esprit.bankaccount.exception.InsufficientFundsException;

class BankAccountTest {

    private BankAccount account;

    @BeforeEach
    void setUp() {
        account = BankAccount.create("TN000000000000000001", 1L, AccountType.CURRENT, "TND");
        account.credit(new BigDecimal("100"));
    }

    @Test
    void debitReducesBalance() {
        account.debit(new BigDecimal("30"));
        assertThat(account.getBalance()).isEqualByComparingTo("70");
    }

    @Test
    void debitBeyondBalanceIsRejected() {
        assertThatThrownBy(() -> account.debit(new BigDecimal("100.01")))
                .isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    void reservedFundsCannotBeSpent() {
        account.reserveFunds(new BigDecimal("80"));
        assertThat(account.getAvailableBalance()).isEqualByComparingTo("20");
        assertThatThrownBy(() -> account.debit(new BigDecimal("30")))
                .isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    void captureTurnsReservationIntoDebit() {
        account.reserveFunds(new BigDecimal("40"));
        account.captureFunds(new BigDecimal("40"));
        assertThat(account.getBalance()).isEqualByComparingTo("60");
        assertThat(account.getReservedAmount()).isEqualByComparingTo("0");
    }

    @Test
    void releaseRestoresAvailableBalance() {
        account.reserveFunds(new BigDecimal("40"));
        account.releaseFunds(new BigDecimal("40"));
        assertThat(account.getAvailableBalance()).isEqualByComparingTo("100");
    }

    @Test
    void frozenAccountRejectsDebitButAcceptsCredit() {
        account.freeze();
        assertThatThrownBy(() -> account.debit(BigDecimal.ONE)).isInstanceOf(BusinessRuleException.class);
        account.credit(BigDecimal.TEN);
        assertThat(account.getBalance()).isEqualByComparingTo("110");
    }

    @Test
    void closeRequiresZeroBalance() {
        assertThatThrownBy(() -> account.close()).isInstanceOf(BusinessRuleException.class);
        account.debit(new BigDecimal("100"));
        account.close();
        assertThat(account.getStatus()).isEqualTo(AccountStatus.CLOSED);
        assertThat(account.getClosedAt()).isNotNull();
    }

    @Test
    void negativeOrZeroAmountsAreRejected() {
        assertThatThrownBy(() -> account.credit(BigDecimal.ZERO)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> account.debit(new BigDecimal("-5"))).isInstanceOf(BusinessRuleException.class);
    }
}
