package com.bank.cardpayment.repository;

import com.bank.cardpayment.entity.CardStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CardStatusHistoryRepository extends JpaRepository<CardStatusHistory, Long> {
    List<CardStatusHistory> findByCardIdOrderByChangeDateDesc(Long cardId);
}