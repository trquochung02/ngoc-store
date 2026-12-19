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
public class SimulatePaymentRequest {
    private String orderCode;
    private BigDecimal amount;
    private String senderBank;
}
