package com.ngocstore.payment.dto;

import lombok.*;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimulatePaymentRequest {
    private String orderCode;
    private BigDecimal amount;
    private String senderBank;
}
