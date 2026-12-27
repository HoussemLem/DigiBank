package com.bank.cardpayment.controller;

import com.bank.cardpayment.entity.CardType;
import com.bank.cardpayment.service.CardTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/card-types")
@RequiredArgsConstructor
public class CardTypeController {

    private final CardTypeService service;

    @GetMapping
    public List<CardType> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public CardType getById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public CardType create(@Valid @RequestBody CardType cardType) {
        return service.create(cardType);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public CardType update(@PathVariable Long id, @Valid @RequestBody CardType cardType) {
        return service.update(id, cardType);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
