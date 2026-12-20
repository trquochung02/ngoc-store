package com.ngocstore.catalog.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal price;

    @Builder.Default
    private Integer stock = 1;

    private String gemType;
    private String bangleType;
    private String wristSize;
    private String origin;
    private String color;
    private String dimensions;
    private String weight;
    private String certification;
    private String videoUrl;

    @Builder.Default
    private Boolean featured = false;

    @Builder.Default
    private String status = "ACTIVE";

    // Denormalized Saler Attribution (No cross-service DB FK!)
    @Column(nullable = false)
    private Long salerId;
    private String salerName;
    private String salerPhone;
    private String salerAddress;
    private String shopName;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "category_id")
    private Category category;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<ProductImage> images = new ArrayList<>();

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
