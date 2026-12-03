package tn.esprit.bankaccount.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import tn.esprit.bankaccount.entity.LedgerEntry;
import tn.esprit.bankaccount.enums.EntryType;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    Optional<LedgerEntry> findByAccountIdAndReferenceAndType(Long accountId, String reference, EntryType type);

    Page<LedgerEntry> findByAccountIdAndCreatedAtBetweenOrderByCreatedAtDesc(
            Long accountId, Instant from, Instant to, Pageable pageable);
}
