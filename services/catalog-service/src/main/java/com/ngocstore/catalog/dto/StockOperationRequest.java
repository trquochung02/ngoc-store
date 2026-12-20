package com.ngocstore.catalog.dto;

import lombok.*;
import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StockOperationRequest {
    private List<ItemQty> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemQty {
        private Long productId;
        private Integer quantity;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReservedItemSnapshot {
        private Long productId;
        private String productName;
        private String productImage;
        private String bangleType;
        private String wristSize;
        private Integer quantity;
        private BigDecimal price;
        private Long salerId;
        private String salerName;
        private String shopName;
    }
}
