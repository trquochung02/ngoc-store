package com.ngocstore.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BankWebhookRequest {
    private Long id;
    private String gateway;
    private String accountNumber;
    private BigDecimal transferAmount;
    private BigDecimal amountIn;
    private String content;
    private String transactionContent;
    private String referenceCode;
    private String referenceNumber;
    private String transactionDate;
}
