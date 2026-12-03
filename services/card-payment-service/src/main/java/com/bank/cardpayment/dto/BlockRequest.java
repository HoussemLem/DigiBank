package com.bank.cardpayment.dto;

import lombok.Data;

@Data
public class BlockRequest {
    private String reason;
    private Long changedBy;
}