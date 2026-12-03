package com.digibank.loancredit.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AccountValidationResponse(Long accountId, String currency, String status, boolean valid) {
}
