package com.bank.cardpayment.repository;

import com.bank.cardpayment.entity.Card;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CardRepository extends JpaRepository<Card, Long> {
    List<Card> findByClientId(Long clientId);
    List<Card> findByAccountId(Long accountId);
    boolean existsByCardNumber(String cardNumber);
}