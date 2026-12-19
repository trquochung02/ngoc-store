package com.ngocstore.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 100)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(name = "full_name")
    private String fullName;

    private String email;

    private String phone;

    private String address;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    // Saler specific settings for VietQR & Bank payment
    @Column(name = "shop_name")
    private String shopName;

    @Column(name = "bank_name")
    private String bankName; // e.g. "MBBank", "Vietcombank"

    @Column(name = "bank_code")
    private String bankCode; // e.g. "MB", "VCB", or BIN "970422"

    @Column(name = "bank_account_no")
    private String bankAccountNo; // e.g. "0988888888"

    @Column(name = "bank_account_name")
    private String bankAccountName; // e.g. "NGUYEN VAN QUY"

    @Column(name = "is_active")
    @Builder.Default
    private Boolean active = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (active == null) {
            active = true;
        }
    }
}
