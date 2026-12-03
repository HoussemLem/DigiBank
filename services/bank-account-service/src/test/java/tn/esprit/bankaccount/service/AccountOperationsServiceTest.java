package tn.esprit.bankaccount.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import tn.esprit.bankaccount.dto.LedgerEntryResponse;
import tn.esprit.bankaccount.entity.BankAccount;
import tn.esprit.bankaccount.entity.FundsReservation;
import tn.esprit.bankaccount.entity.LedgerEntry;
import tn.esprit.bankaccount.enums.AccountType;
import tn.esprit.bankaccount.enums.EntryType;
import tn.esprit.bankaccount.enums.ReservationStatus;
import tn.esprit.bankaccount.exception.BusinessRuleException;
import tn.esprit.bankaccount.repository.AccountStatusHistoryRepository;
import tn.esprit.bankaccount.repository.BankAccountRepository;
import tn.esprit.bankaccount.repository.FundsReservationRepository;
import tn.esprit.bankaccount.repository.LedgerEntryRepository;

@ExtendWith(MockitoExtension.class)
class AccountOperationsServiceTest {

    @Mock BankAccountRepository accounts;
    @Mock LedgerEntryRepository ledger;
    @Mock FundsReservationRepository reservations;
    @Mock AccountStatusHistoryRepository history;
    @InjectMocks AccountOperationsService service;

    private BankAccount account;

    @BeforeEach
    void setUp() {
        account = BankAccount.create("TN000000000000000001", 7L, AccountType.CURRENT, "TND");
        account.credit(new BigDecimal("100"));
        ReflectionTestUtils.setField(account, "id", 1L);
    }

    @Test
    void debitIsAppliedAndWrittenToTheLedger() {
        when(accounts.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(ledger.findByAccountIdAndReferenceAndType(1L, "REF-1", EntryType.DEBIT)).thenReturn(Optional.empty());
        when(ledger.save(any(LedgerEntry.class))).thenAnswer(i -> i.getArgument(0));

        LedgerEntryResponse response = service.debit(1L, new BigDecimal("30"), "REF-1", "TND");

        assertThat(account.getBalance()).isEqualByComparingTo("70");
        assertThat(response.balanceAfter()).isEqualByComparingTo("70");
        assertThat(response.type()).isEqualTo(EntryType.DEBIT);
    }

    @Test
    void replayingTheSameReferenceDoesNotDebitTwice() {
        LedgerEntry original = LedgerEntry.of(account, "REF-1", EntryType.DEBIT, new BigDecimal("30"));
        when(accounts.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(ledger.findByAccountIdAndReferenceAndType(1L, "REF-1", EntryType.DEBIT))
                .thenReturn(Optional.of(original));

        service.debit(1L, new BigDecimal("30"), "REF-1", "TND");

        assertThat(account.getBalance()).isEqualByComparingTo("100");
        verify(ledger, never()).save(any(LedgerEntry.class));
    }

    @Test
    void sameReferenceWithAnotherAmountIsRejected() {
        LedgerEntry original = LedgerEntry.of(account, "REF-1", EntryType.DEBIT, new BigDecimal("30"));
        when(accounts.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(ledger.findByAccountIdAndReferenceAndType(1L, "REF-1", EntryType.DEBIT))
                .thenReturn(Optional.of(original));

        assertThatThrownBy(() -> service.debit(1L, new BigDecimal("31"), "REF-1", "TND"))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void currencyMismatchIsRejected() {
        when(accounts.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(ledger.findByAccountIdAndReferenceAndType(1L, "REF-2", EntryType.CREDIT)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.credit(1L, BigDecimal.TEN, "REF-2", "EUR"))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void captureTurnsTheReservationIntoADebit() {
        account.reserveFunds(new BigDecimal("40"));
        FundsReservation reservation =
                FundsReservation.create(account, "PAY-1", new BigDecimal("40"), Instant.now().plusSeconds(600));
        when(reservations.findByReferenceForUpdate("PAY-1")).thenReturn(Optional.of(reservation));
        when(accounts.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(ledger.save(any(LedgerEntry.class))).thenAnswer(i -> i.getArgument(0));

        service.captureFunds("PAY-1");

        assertThat(account.getBalance()).isEqualByComparingTo("60");
        assertThat(account.getReservedAmount()).isEqualByComparingTo("0");
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CAPTURED);
    }

    @Test
    void expiredReservationCannotBeCaptured() {
        account.reserveFunds(new BigDecimal("40"));
        FundsReservation reservation =
                FundsReservation.create(account, "PAY-2", new BigDecimal("40"), Instant.now().minusSeconds(5));
        when(reservations.findByReferenceForUpdate("PAY-2")).thenReturn(Optional.of(reservation));
        when(accounts.findByIdForUpdate(1L)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> service.captureFunds("PAY-2")).isInstanceOf(BusinessRuleException.class);
        verify(ledger, never()).save(any(LedgerEntry.class));
    }

    @Test
    void releaseGivesTheFundsBackAndIsIdempotent() {
        account.reserveFunds(new BigDecimal("40"));
        FundsReservation reservation =
                FundsReservation.create(account, "PAY-3", new BigDecimal("40"), Instant.now().plusSeconds(600));
        when(reservations.findByReferenceForUpdate("PAY-3")).thenReturn(Optional.of(reservation));
        when(accounts.findByIdForUpdate(1L)).thenReturn(Optional.of(account));

        service.releaseFunds("PAY-3");
        service.releaseFunds("PAY-3");

        assertThat(account.getAvailableBalance()).isEqualByComparingTo("100");
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.RELEASED);
    }
}
