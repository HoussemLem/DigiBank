package com.bank.cardpayment.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AccountValidationDto(Long accountId, Long ownerId, String currency, String status, boolean active) {
}
