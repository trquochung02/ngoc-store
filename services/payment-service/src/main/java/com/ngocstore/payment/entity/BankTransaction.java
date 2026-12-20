package com.ngocstore.payment.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bank_transactions", indexes = {
        @Index(name = "idx_bank_tx_ref", columnList = "referenceNumber"),
        @Index(name = "idx_bank_tx_order_code", columnList = "orderCode")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BankTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;

    @Column(nullable = false)
    private String orderCode;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(precision = 15, scale = 2)
    private BigDecimal expectedAmount;

    private String bankAccount;
    private String gateway;
    private String status;

    @Column(unique = true)
    private String referenceNumber;

    @Column(columnDefinition = "TEXT")
    private String transactionContent;

    private LocalDateTime transactionTime;
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (transactionTime == null) transactionTime = LocalDateTime.now();
    }
}
