package com.bank.cardpayment.service;

import com.bank.cardpayment.dto.BlockRequest;
import com.bank.cardpayment.dto.CardRequest;
import com.bank.cardpayment.dto.LimitsRequest;
import com.bank.cardpayment.entity.Card;
import com.bank.cardpayment.entity.CardStatus;
import com.bank.cardpayment.entity.CardStatusHistory;
import com.bank.cardpayment.entity.CardType;
import com.bank.cardpayment.exception.ResourceNotFoundException;
import com.bank.cardpayment.repository.CardRepository;
import com.bank.cardpayment.repository.CardStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
@Transactional
public class CardService {

    private final CardRepository cardRepository;
    private final CardStatusHistoryRepository historyRepository;
    private final CardTypeService cardTypeService;
    private final BankAccountGateway bankAccountGateway;

    @Transactional(readOnly = true)
    public List<Card> findAll() {
        return cardRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Card findById(Long id) {
        return cardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Carte introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<Card> findByClient(Long clientId) {
        return cardRepository.findByClientId(clientId);
    }

    @Transactional(readOnly = true)
    public List<CardStatusHistory> history(Long cardId) {
        findById(cardId);
        return historyRepository.findByCardIdOrderByChangeDateDesc(cardId);
    }

    public Card create(CardRequest req) {
        bankAccountGateway.assertAccountValid(req.getAccountId());
        CardType type = cardTypeService.findById(req.getCardTypeId());

        Card card = new Card();
        card.setCardNumber(generateCardNumber());
        card.setAccountId(req.getAccountId());
        card.setClientId(req.getClientId());
        card.setHolderName(req.getHolderName());
        card.setCardType(type);
        card.setExpiryDate(req.getExpiryDate() != null ? req.getExpiryDate() : LocalDate.now().plusYears(4));
        card.setDailyLimit(req.getDailyLimit() != null ? req.getDailyLimit() : type.getDefaultDailyLimit());
        card.setMonthlyLimit(req.getMonthlyLimit() != null ? req.getMonthlyLimit() : type.getDefaultMonthlyLimit());
        card.setOnlinePaymentEnabled(req.isOnlinePaymentEnabled());
        card.setStatus(CardStatus.PENDING);
        return cardRepository.save(card);
    }

    public Card update(Long id, CardRequest req) {
        Card card = findById(id);
        card.setHolderName(req.getHolderName());
        card.setAccountId(req.getAccountId());
        card.setClientId(req.getClientId());
        card.setCardType(cardTypeService.findById(req.getCardTypeId()));
        if (req.getExpiryDate() != null) card.setExpiryDate(req.getExpiryDate());
        if (req.getDailyLimit() != null) card.setDailyLimit(req.getDailyLimit());
        if (req.getMonthlyLimit() != null) card.setMonthlyLimit(req.getMonthlyLimit());
        card.setOnlinePaymentEnabled(req.isOnlinePaymentEnabled());
        return cardRepository.save(card);
    }

    public void delete(Long id) {
        cardRepository.delete(findById(id));
    }

    public Card activate(Long id) {
        Card card = findById(id);
        if (card.isExpired()) {
            throw new IllegalStateException("Impossible d'activer une carte expirée");
        }
        CardStatus old = card.getStatus();
        card.activate();
        saveHistory(card, old, "Activation", null);
        return cardRepository.save(card);
    }

    public Card block(Long id, BlockRequest req) {
        Card card = findById(id);
        CardStatus old = card.getStatus();
        card.block(req.getReason());
        saveHistory(card, old, req.getReason(), req.getChangedBy());
        return cardRepository.save(card);
    }

    public Card unblock(Long id, BlockRequest req) {
        Card card = findById(id);
        if (card.getStatus() != CardStatus.BLOCKED) {
            throw new IllegalStateException("La carte n'est pas bloquée");
        }
        CardStatus old = card.getStatus();
        card.unblock();
        saveHistory(card, old, "Déblocage", req.getChangedBy());
        return cardRepository.save(card);
    }

    public Card updateLimits(Long id, LimitsRequest req) {
        Card card = findById(id);
        card.setLimits(req.getDailyLimit(), req.getMonthlyLimit());
        return cardRepository.save(card);
    }

    private void saveHistory(Card card, CardStatus oldStatus, String reason, Long changedBy) {
        CardStatusHistory h = new CardStatusHistory();
        h.setCard(card);
        h.setOldStatus(oldStatus);
        h.setNewStatus(card.getStatus());
        h.setReason(reason);
        h.setChangedBy(changedBy);
        h.setChangeDate(LocalDateTime.now());
        historyRepository.save(h);
    }

    private String generateCardNumber() {
        String number;
        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 16; i++) {
                sb.append(ThreadLocalRandom.current().nextInt(10));
            }
            number = sb.toString();
        } while (cardRepository.existsByCardNumber(number));
        return number;
    }
}