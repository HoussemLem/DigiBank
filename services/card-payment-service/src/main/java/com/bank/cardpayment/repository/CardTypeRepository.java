package com.bank.cardpayment.repository;

import com.bank.cardpayment.entity.CardType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CardTypeRepository extends JpaRepository<CardType, Long> {
}