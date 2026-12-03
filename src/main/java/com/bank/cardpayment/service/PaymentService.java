package com.bank.cardpayment.service;

import com.bank.cardpayment.dto.PaymentRequest;
import com.bank.cardpayment.entity.Card;
import com.bank.cardpayment.entity.Payment;
import com.bank.cardpayment.entity.PaymentStatus;
import com.bank.cardpayment.exception.ResourceNotFoundException;
import com.bank.cardpayment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final CardService cardService;

    @Transactional(readOnly = true)
    public List<Payment> findAll() {
        return paymentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Payment findById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Paiement introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<Payment> findByCard(Long cardId) {
        return paymentRepository.findByCardId(cardId);
    }

    public Payment create(PaymentRequest req) {
        Card card = cardService.findById(req.getCardId());

        Payment payment = new Payment();
        payment.setReference("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        payment.setCard(card);
        payment.setAmount(req.getAmount());
        payment.setCurrency(req.getCurrency());
        payment.setMerchantName(req.getMerchantName());
        payment.setStatus(PaymentStatus.PENDING);

        payment.authorize();
        return paymentRepository.save(payment);
    }

    public Payment confirm(Long id) {
        Payment payment = findById(id);
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new IllegalStateException("Seul un paiement PENDING peut être confirmé");
        }
        payment.confirm();
        return paymentRepository.save(payment);
    }

    public Payment cancel(Long id) {
        Payment payment = findById(id);
        if (payment.getStatus() == PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Un paiement COMPLETED ne peut pas être annulé");
        }
        payment.cancel();
        return paymentRepository.save(payment);
    }

    public void delete(Long id) {
        paymentRepository.delete(findById(id));
    }
}