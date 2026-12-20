package com.ngocstore.catalog.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class ProductRequest {
    private String name;
    private String description;
    private BigDecimal price;
    private Integer stock;
    private Long categoryId;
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
    private List<String> imageUrls;
}
