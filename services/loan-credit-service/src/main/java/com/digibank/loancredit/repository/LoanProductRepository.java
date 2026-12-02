package com.digibank.loancredit.repository;

import com.digibank.loancredit.domain.model.LoanProduct;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LoanProductRepository extends JpaRepository<LoanProduct, Long> {

    Optional<LoanProduct> findByCode(String code);

    boolean existsByCode(String code);

    List<LoanProduct> findByActiveTrue();

    Page<LoanProduct> findByActive(boolean active, Pageable pageable);
}
