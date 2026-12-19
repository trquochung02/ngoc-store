package com.ngocstore.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckoutResponse {
    private boolean splitBySaler;
    private int orderCount;
    private BigDecimal grandTotal;
    private OrderResponse primaryOrder;
    private List<OrderResponse> orders;
}
