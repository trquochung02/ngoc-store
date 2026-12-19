package com.ngocstore.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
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

    @Column(nullable = false)
    @Builder.Default
    private Integer stock = 1;

    @Column(name = "gem_type")
    private String gemType;

    @Column(name = "bangle_type", length = 100)
    private String bangleType; // Bản Hẹ, Bản Đũa, Bản Quý Phi, Bản Tròn, Chột Vòng / Lõi Ngọc

    @Column(name = "wrist_size", length = 50)
    private String wristSize; // Ni 52mm, Ni 54mm, Ni 56mm...

    private String origin;

    private String color;

    private String dimensions;

    private String weight;

    private String certification;

    @Column(name = "video_url", length = 1000)
    private String videoUrl;

    @Column(name = "is_featured")
    @Builder.Default
    private Boolean featured = false;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "ACTIVE"; // ACTIVE, SOLD_OUT, HIDDEN

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "saler_id", nullable = false)
    private User saler;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "category_id")
    private Category category;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<ProductImage> images = new ArrayList<>();

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = "ACTIVE";
        }
    }
}
