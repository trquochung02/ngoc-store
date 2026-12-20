package com.ngocstore.catalog.dto;

import com.ngocstore.catalog.entity.Product;
import com.ngocstore.catalog.entity.ProductImage;
import lombok.*;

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
    private String bangleType;
    private String wristSize;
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
        List<String> images = p.getImages() != null
                ? p.getImages().stream().map(ProductImage::getImageUrl).collect(Collectors.toList())
                : Collections.emptyList();
        String primary = null;
        if (p.getImages() != null && !p.getImages().isEmpty()) {
            primary = p.getImages().stream()
                    .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                    .findFirst()
                    .map(ProductImage::getImageUrl)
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
                .salerId(p.getSalerId())
                .salerName(p.getSalerName())
                .salerPhone(p.getSalerPhone())
                .salerAddress(p.getSalerAddress())
                .shopName(p.getShopName())
                .primaryImageUrl(primary)
                .imageUrls(images)
                .createdAt(p.getCreatedAt())
                .build();
    }
}
