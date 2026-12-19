package com.ngocstore.dto;

import lombok.Data;
import java.util.List;

@Data
public class OrderCheckoutRequest {
    // List of items in the order
    private List<CartItemDto> items;

    // Buyer information (required for both Guest and logged-in users)
    private String customerName;
    private String customerPhone;
    private String customerAddress;
    private String customerNote;

    // Optional: if logged in
    private Long buyerId;
}
