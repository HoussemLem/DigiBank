package com.digibank.transaction.dto;

/** Optional body of POST /api/transfers/{id}/cancel. */
public record CancelRequest(String reason) {}
