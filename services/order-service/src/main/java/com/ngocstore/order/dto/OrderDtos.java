package com.ngocstore.order.dto;

import com.ngocstore.order.entity.Order;
import com.ngocstore.order.entity.PaymentStatus;
import com.ngocstore.order.entity.ShippingStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class OrderDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CartItemDto {
        private Long productId;
        private Integer quantity;
    }

    @Data
    public static class OrderCheckoutRequest {
        private List<CartItemDto> items;
        private String customerName;
        private String customerPhone;
        private String customerAddress;
        private String customerNote;
        private Long buyerId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CheckoutResponse {
        private boolean splitBySaler;
        private int orderCount;
        private BigDecimal grandTotal;
        private OrderResponse primaryOrder;
        private List<OrderResponse> orders;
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

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SalerSnapshot {
        private Long id;
        private String fullName;
        private String phone;
        private String address;
        private String shopName;
        private String bankName;
        private String bankCode;
        private String bankAccountNo;
        private String bankAccountName;
    }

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

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderResponse {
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

        private String customerName;
        private String customerPhone;
        private String customerAddress;
        private String customerNote;
        private Long buyerId;
        private Boolean addressMasked;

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
        private List<OrderItemResponse> items;

        public static OrderResponse fromEntity(Order order) {
            return fromEntity(order, false);
        }

        public static OrderResponse fromEntity(Order o, boolean maskPrivacy) {
            if (o == null) return null;
            List<OrderItemResponse> itemDtos = o.getItems() != null
                    ? o.getItems().stream().map(it -> OrderItemResponse.builder()
                        .id(it.getId()).productId(it.getProductId()).productName(it.getProductName())
                        .productImage(it.getProductImage()).bangleType(it.getBangleType())
                        .wristSize(it.getWristSize()).quantity(it.getQuantity())
                        .price(it.getPrice()).totalPrice(it.getTotalPrice()).build())
                    .collect(Collectors.toList()) : null;

            BigDecimal total = o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO;
            BigDecimal paid = o.getPaidAmount() != null ? o.getPaidAmount() : BigDecimal.ZERO;
            BigDecimal remaining = total.subtract(paid).max(BigDecimal.ZERO);

            String displayAddress = maskPrivacy ? maskAddress(o.getCustomerAddress()) : o.getCustomerAddress();
            String displayPhone = maskPrivacy ? maskPhone(o.getCustomerPhone()) : o.getCustomerPhone();

            return OrderResponse.builder()
                    .id(o.getId()).orderCode(o.getOrderCode()).totalAmount(total).paidAmount(paid)
                    .remainingAmount(remaining).paymentStatus(o.getPaymentStatus()).shippingStatus(o.getShippingStatus())
                    .shippingCarrier(o.getShippingCarrier()).trackingNumber(o.getTrackingNumber())
                    .paymentMethod(o.getPaymentMethod()).qrCodeUrl(o.getQrCodeUrl())
                    .paidAt(o.getPaidAt()).expiresAt(o.getExpiresAt()).createdAt(o.getCreatedAt())
                    .customerName(o.getCustomerName()).customerPhone(displayPhone).customerAddress(displayAddress)
                    .customerNote(maskPrivacy ? null : o.getCustomerNote()).buyerId(o.getBuyerId())
                    .addressMasked(maskPrivacy).salerId(o.getSalerId()).salerName(o.getSalerName())
                    .salerPhone(o.getSalerPhone()).salerAddress(o.getSalerAddress()).shopName(o.getShopName())
                    .bankName(o.getBankName()).bankCode(o.getBankCode()).bankAccountNo(o.getBankAccountNo())
                    .bankAccountName(o.getBankAccountName()).transferContent(o.getOrderCode())
                    .items(itemDtos).build();
        }

        private static String maskAddress(String address) {
            if (address == null || address.isBlank()) return "";
            String[] parts = address.split(",");
            if (parts.length >= 2) return "***, " + parts[parts.length - 2].trim() + ", " + parts[parts.length - 1].trim();
            return address.length() <= 6 ? "***" : "***" + address.substring(address.length() - 6);
        }

        private static String maskPhone(String phone) {
            if (phone == null || phone.length() < 6) return phone;
            return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 3);
        }
    }
}
