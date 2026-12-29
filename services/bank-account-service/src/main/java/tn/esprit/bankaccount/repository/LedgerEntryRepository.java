package tn.esprit.bankaccount.repository;

import java.time.Instant;
import java.util.Optional;
import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import tn.esprit.bankaccount.entity.LedgerEntry;
import tn.esprit.bankaccount.enums.EntryType;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    @org.springframework.data.jpa.repository.Query("select coalesce(sum(e.amount), 0) from LedgerEntry e where e.account.id = :accountId and e.type = :type and e.createdAt >= :from")
    BigDecimal sumByAccountAndTypeSince(@org.springframework.data.repository.query.Param("accountId") Long accountId,
                                        @org.springframework.data.repository.query.Param("type") EntryType type,
                                        @org.springframework.data.repository.query.Param("from") Instant from);

    Optional<LedgerEntry> findByAccountIdAndReferenceAndType(Long accountId, String reference, EntryType type);

    Page<LedgerEntry> findByAccountIdAndCreatedAtBetweenOrderByCreatedAtDesc(
            Long accountId, Instant from, Instant to, Pageable pageable);
}
