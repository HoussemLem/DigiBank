package com.bank.cardpayment.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AccountValidationDto(Long accountId, String currency, String status, boolean valid) {
}
