package com.bank.cardpayment.controller;

import com.bank.cardpayment.dto.BlockRequest;
import com.bank.cardpayment.dto.CardRequest;
import com.bank.cardpayment.dto.LimitsRequest;
import com.bank.cardpayment.entity.Card;
import com.bank.cardpayment.entity.CardStatusHistory;
import com.bank.cardpayment.service.CardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
public class CardController {

    private final CardService service;

    @GetMapping
    public List<Card> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Card getById(@PathVariable Long id) {
        return service.findById(id);
    }

    @GetMapping("/client/{clientId}")
    public List<Card> getByClient(@PathVariable Long clientId) {
        return service.findByClient(clientId);
    }

    @GetMapping("/{id}/history")
    public List<CardStatusHistory> history(@PathVariable Long id) {
        return service.history(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Card create(@Valid @RequestBody CardRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public Card update(@PathVariable Long id, @Valid @RequestBody CardRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PatchMapping("/{id}/activate")
    public Card activate(@PathVariable Long id) {
        return service.activate(id);
    }

    @PatchMapping("/{id}/block")
    public Card block(@PathVariable Long id, @RequestBody BlockRequest request) {
        return service.block(id, request);
    }

    @PatchMapping("/{id}/unblock")
    public Card unblock(@PathVariable Long id, @RequestBody(required = false) BlockRequest request) {
        return service.unblock(id, request != null ? request : new BlockRequest());
    }

    @PatchMapping("/{id}/limits")
    public Card limits(@PathVariable Long id, @Valid @RequestBody LimitsRequest request) {
        return service.updateLimits(id, request);
    }
}