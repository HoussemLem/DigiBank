package tn.esprit.bankaccount.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import tn.esprit.bankaccount.entity.BankAccount;
import tn.esprit.bankaccount.enums.AccountStatus;

public interface BankAccountRepository
        extends JpaRepository<BankAccount, Long>, JpaSpecificationExecutor<BankAccount> {

    Optional<BankAccount> findByAccountNumber(String accountNumber);

    boolean existsByAccountNumber(String accountNumber);

    boolean existsByOwnerId(Long ownerId);

    List<BankAccount> findByOwnerId(Long ownerId);

    List<BankAccount> findByOwnerIdAndStatus(Long ownerId, AccountStatus status);

    /** Row lock: serialises concurrent money movements on the same account. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from BankAccount a where a.id = :id")
    Optional<BankAccount> findByIdForUpdate(@Param("id") Long id);
}
