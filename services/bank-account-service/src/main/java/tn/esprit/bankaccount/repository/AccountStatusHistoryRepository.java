package tn.esprit.bankaccount.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.esprit.bankaccount.entity.AccountStatusHistory;

public interface AccountStatusHistoryRepository extends JpaRepository<AccountStatusHistory, Long> {

    List<AccountStatusHistory> findByAccountIdOrderByChangedAtDescIdDesc(Long accountId);

    Optional<AccountStatusHistory> findFirstByAccountIdOrderByChangedAtDescIdDesc(Long accountId);
}
