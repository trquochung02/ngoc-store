package com.ngocstore.dto;

import com.ngocstore.entity.Order;
import com.ngocstore.entity.PaymentStatus;
import com.ngocstore.entity.ShippingStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {
    private Long id;
    private String orderCode;
    private BigDecimal totalAmount;
    private BigDecimal paidAmount;
    private BigDecimal remainingAmount;
    private PaymentStatus paymentStatus;
    private ShippingStatus shippingStatus;
    private String shippingCarrier;
    private String trackingNumber;
    private String paymentMethod;
    private String qrCodeUrl;
    private LocalDateTime paidAt;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;

    // Customer Info
    private String customerName;
    private String customerPhone;
    private String customerAddress;
    private String customerNote;
    private Long buyerId;
    private Boolean addressMasked;

    // Saler & Bank info
    private Long salerId;
    private String salerName;
    private String salerPhone;
    private String salerAddress;
    private String shopName;
    private String bankName;
    private String bankCode;
    private String bankAccountNo;
    private String bankAccountName;
    private String transferContent;

    // Items
    private List<OrderItemResponse> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemResponse {
        private Long id;
        private Long productId;
        private String productName;
        private String productImage;
        private String bangleType;
        private String wristSize;
        private Integer quantity;
        private BigDecimal price;
        private BigDecimal totalPrice;
    }

    public static OrderResponse fromEntity(Order order) {
        return fromEntity(order, false);
    }

    public static OrderResponse fromEntity(Order order, boolean maskPrivacy) {
        if (order == null) return null;

        List<OrderItemResponse> itemDtos = order.getItems() != null ?
                order.getItems().stream().map(it -> OrderItemResponse.builder()
                        .id(it.getId())
                        .productId(it.getProduct() != null ? it.getProduct().getId() : null)
                        .productName(it.getProductName())
                        .productImage(it.getProductImage())
                        .bangleType(it.getBangleType() != null ? it.getBangleType()
                                : (it.getProduct() != null ? it.getProduct().getBangleType() : null))
                        .wristSize(it.getWristSize() != null ? it.getWristSize()
                                : (it.getProduct() != null ? it.getProduct().getWristSize() : null))
                        .quantity(it.getQuantity())
                        .price(it.getPrice())
                        .totalPrice(it.getTotalPrice())
                        .build()
                ).collect(Collectors.toList()) : null;

        var saler = order.getSaler();
        BigDecimal total = order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO;
        BigDecimal paid = order.getPaidAmount() != null ? order.getPaidAmount() : BigDecimal.ZERO;
        BigDecimal remaining = total.subtract(paid).max(BigDecimal.ZERO);

        String displayAddress = order.getCustomerAddress();
        String displayPhone = order.getCustomerPhone();
        if (maskPrivacy) {
            displayAddress = maskAddress(displayAddress);
            displayPhone = maskPhone(displayPhone);
        }

        return OrderResponse.builder()
                .id(order.getId())
                .orderCode(order.getOrderCode())
                .totalAmount(total)
                .paidAmount(paid)
                .remainingAmount(remaining)
                .paymentStatus(order.getPaymentStatus())
                .shippingStatus(order.getShippingStatus())
                .shippingCarrier(order.getShippingCarrier())
                .trackingNumber(order.getTrackingNumber())
                .paymentMethod(order.getPaymentMethod())
                .qrCodeUrl(order.getQrCodeUrl())
                .paidAt(order.getPaidAt())
                .expiresAt(order.getExpiresAt())
                .createdAt(order.getCreatedAt())
                .customerName(order.getCustomerName())
                .customerPhone(displayPhone)
                .customerAddress(displayAddress)
                .customerNote(maskPrivacy ? null : order.getCustomerNote())
                .buyerId(order.getBuyer() != null ? order.getBuyer().getId() : null)
                .addressMasked(maskPrivacy)
                .salerId(saler != null ? saler.getId() : null)
                .salerName(saler != null ? saler.getFullName() : null)
                .salerPhone(saler != null ? saler.getPhone() : null)
                .salerAddress(saler != null ? saler.getAddress() : null)
                .shopName(saler != null ? saler.getShopName() : null)
                .bankName(saler != null ? saler.getBankName() : null)
                .bankCode(saler != null ? saler.getBankCode() : null)
                .bankAccountNo(saler != null ? saler.getBankAccountNo() : null)
                .bankAccountName(saler != null ? saler.getBankAccountName() : null)
                .transferContent(order.getOrderCode())
                .items(itemDtos)
                .build();
    }

    private static String maskAddress(String address) {
        if (address == null || address.isBlank()) return "";
        String[] parts = address.split(",");
        if (parts.length >= 2) {
            return "***, " + parts[parts.length - 2].trim() + ", " + parts[parts.length - 1].trim();
        }
        if (address.length() <= 6) return "***";
        return "***" + address.substring(address.length() - 6);
    }

    private static String maskPhone(String phone) {
        if (phone == null || phone.length() < 6) return phone;
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 3);
    }
}
