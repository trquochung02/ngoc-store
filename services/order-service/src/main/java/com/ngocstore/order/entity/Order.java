package com.ngocstore.order.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders", indexes = {
        @Index(name = "idx_orders_code", columnList = "orderCode"),
        @Index(name = "idx_orders_phone", columnList = "customerPhone"),
        @Index(name = "idx_orders_saler", columnList = "salerId")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String orderCode;

    // Denormalized User & Saler Bank Snapshots (Zero cross-service DB FKs!)
    private Long buyerId;
    @Column(nullable = false)
    private Long salerId;
    private String salerName;
    private String salerPhone;
    private String salerAddress;
    private String shopName;
    private String bankName;
    private String bankCode;
    private String bankAccountNo;
    private String bankAccountName;

    @Column(nullable = false)
    private String customerName;
    @Column(nullable = false)
    private String customerPhone;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String customerAddress;
    @Column(columnDefinition = "TEXT")
    private String customerNote;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal totalAmount;

    @Column(precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private ShippingStatus shippingStatus = ShippingStatus.PENDING;

    private String shippingCarrier;
    private String trackingNumber;
    @Builder.Default
    private String paymentMethod = "VIETQR";

    @Column(length = 1000)
    private String qrCodeUrl;

    private LocalDateTime paidAt;
    private LocalDateTime expiresAt;
    @Builder.Default
    private Boolean stockRestored = false;
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<OrderItem> items = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (paidAmount == null) paidAmount = BigDecimal.ZERO;
        if (stockRestored == null) stockRestored = false;
    }
}
