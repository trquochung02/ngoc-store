package com.ngocstore.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bank_transactions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BankTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    @JsonIgnore
    private Order order;

    @Column(name = "order_code", length = 64)
    private String orderCode;

    @Column(precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "expected_amount", precision = 15, scale = 2)
    private BigDecimal expectedAmount;

    @Column(name = "bank_account")
    private String bankAccount;

    @Column(name = "gateway", length = 64)
    private String gateway;

    @Column(name = "status", length = 40)
    @Builder.Default
    private String status = "MATCHED"; // MATCHED, PARTIAL, OVERPAID, ACCOUNT_MISMATCH, UNMATCHED, DUPLICATE

    @Column(name = "reference_number", length = 128)
    private String referenceNumber;

    @Column(name = "transaction_content", length = 1000)
    private String transactionContent;

    @Column(name = "transaction_time")
    private LocalDateTime transactionTime;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.transactionTime == null) {
            this.transactionTime = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = "MATCHED";
        }
    }
}
