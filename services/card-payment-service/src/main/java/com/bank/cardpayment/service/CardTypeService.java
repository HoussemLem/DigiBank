package com.bank.cardpayment.service;

import com.bank.cardpayment.entity.CardType;
import com.bank.cardpayment.exception.ResourceNotFoundException;
import com.bank.cardpayment.repository.CardTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CardTypeService {

    private final CardTypeRepository repository;

    public List<CardType> findAll() {
        return repository.findAll();
    }

    public CardType findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CardType introuvable : " + id));
    }

    public CardType create(CardType cardType) {
        cardType.setId(null);
        return repository.save(cardType);
    }

    public CardType update(Long id, CardType data) {
        CardType existing = findById(id);
        existing.setName(data.getName());
        existing.setAnnualFee(data.getAnnualFee());
        existing.setDefaultDailyLimit(data.getDefaultDailyLimit());
        existing.setDefaultMonthlyLimit(data.getDefaultMonthlyLimit());
        return repository.save(existing);
    }

    public void delete(Long id) {
        repository.delete(findById(id));
    }
}