package com.ngocstore.dto;

import com.ngocstore.entity.Product;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {
    private Long id;
    private String name;
    private String description;
    private BigDecimal price;
    private Integer stock;
    private String gemType;
    private String bangleType; // Bản Hẹ, Bản Đũa, Bản Quý Phi, Bản Tròn, Chột Vòng
    private String wristSize;  // Ni 52mm, Ni 54mm...
    private String origin;
    private String color;
    private String dimensions;
    private String weight;
    private String certification;
    private String videoUrl;
    private Boolean featured;
    private String status;
    private Long categoryId;
    private String categoryName;
    private Long salerId;
    private String salerName;
    private String salerPhone;
    private String salerAddress;
    private String shopName;
    private String primaryImageUrl;
    private List<String> imageUrls;
    private LocalDateTime createdAt;

    public static ProductResponse fromEntity(Product p) {
        if (p == null) return null;

        List<String> images = p.getImages() != null ?
                p.getImages().stream().map(img -> img.getImageUrl()).collect(Collectors.toList()) :
                Collections.emptyList();

        String primary = null;
        if (p.getImages() != null && !p.getImages().isEmpty()) {
            primary = p.getImages().stream()
                    .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                    .findFirst()
                    .map(img -> img.getImageUrl())
                    .orElse(p.getImages().get(0).getImageUrl());
        }

        return ProductResponse.builder()
                .id(p.getId())
                .name(p.getName())
                .description(p.getDescription())
                .price(p.getPrice())
                .stock(p.getStock())
                .gemType(p.getGemType())
                .bangleType(p.getBangleType())
                .wristSize(p.getWristSize())
                .origin(p.getOrigin())
                .color(p.getColor())
                .dimensions(p.getDimensions())
                .weight(p.getWeight())
                .certification(p.getCertification())
                .videoUrl(p.getVideoUrl())
                .featured(p.getFeatured())
                .status(p.getStatus())
                .categoryId(p.getCategory() != null ? p.getCategory().getId() : null)
                .categoryName(p.getCategory() != null ? p.getCategory().getName() : null)
                .salerId(p.getSaler() != null ? p.getSaler().getId() : null)
                .salerName(p.getSaler() != null ? p.getSaler().getFullName() : null)
                .salerPhone(p.getSaler() != null ? p.getSaler().getPhone() : null)
                .salerAddress(p.getSaler() != null ? p.getSaler().getAddress() : null)
                .shopName(p.getSaler() != null ? p.getSaler().getShopName() : null)
                .primaryImageUrl(primary)
                .imageUrls(images)
                .createdAt(p.getCreatedAt())
                .build();
    }
}
