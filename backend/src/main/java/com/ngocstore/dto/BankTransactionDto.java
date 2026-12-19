package com.ngocstore.dto;

import com.ngocstore.entity.BankTransaction;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BankTransactionDto {
    private Long id;
    private Long orderId;
    private String orderCode;
    private BigDecimal amount;
    private BigDecimal expectedAmount;
    private String bankAccount;
    private String gateway;
    private String status;
    private String referenceNumber;
    private String transactionContent;
    private LocalDateTime transactionTime;
    private LocalDateTime createdAt;

    public static BankTransactionDto fromEntity(BankTransaction tx) {
        if (tx == null) return null;
        return BankTransactionDto.builder()
                .id(tx.getId())
                .orderId(tx.getOrder() != null ? tx.getOrder().getId() : null)
                .orderCode(tx.getOrderCode())
                .amount(tx.getAmount())
                .expectedAmount(tx.getExpectedAmount())
                .bankAccount(tx.getBankAccount())
                .gateway(tx.getGateway())
                .status(tx.getStatus())
                .referenceNumber(tx.getReferenceNumber())
                .transactionContent(tx.getTransactionContent())
                .transactionTime(tx.getTransactionTime())
                .createdAt(tx.getCreatedAt())
                .build();
    }
}
