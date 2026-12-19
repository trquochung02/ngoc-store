package com.ngocstore.controller;

import com.ngocstore.dto.CheckoutResponse;
import com.ngocstore.dto.OrderCheckoutRequest;
import com.ngocstore.dto.OrderResponse;
import com.ngocstore.entity.User;
import com.ngocstore.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /**
     * Multi-Saler checkout. Can be called by Guest without token, or by logged-in User.
     * Automatically splits cart by Saler so each shop receives its own VietQR & order.
     */
    @PostMapping("/checkout")
    public ResponseEntity<CheckoutResponse> checkout(
            @RequestBody OrderCheckoutRequest request,
            @AuthenticationPrincipal User user) {

        if (user != null && request.getBuyerId() == null) {
            request.setBuyerId(user.getId());
        }
        return ResponseEntity.ok(orderService.checkout(request));
    }

    /**
     * Get order details by unique orderCode.
     */
    @GetMapping("/code/{orderCode}")
    public ResponseEntity<OrderResponse> getOrderByCode(@PathVariable String orderCode) {
        return ResponseEntity.ok(orderService.getOrderByCode(orderCode));
    }

    /**
     * Polling endpoint to check if payment has arrived (supports PARTIAL, PAID, EXPIRED).
     */
    @GetMapping("/status/{orderCode}")
    public ResponseEntity<OrderResponse> getOrderStatus(@PathVariable String orderCode) {
        return ResponseEntity.ok(orderService.getOrderStatus(orderCode));
    }

    /**
     * Track orders by phone number or order code for guests (masks address on public phone-only lookup).
     */
    @GetMapping("/track")
    public ResponseEntity<List<OrderResponse>> trackOrders(
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String orderCode,
            @AuthenticationPrincipal User user) {

        if (orderCode != null && !orderCode.isBlank()) {
            try {
                return ResponseEntity.ok(Collections.singletonList(orderService.getOrderByCode(orderCode.trim())));
            } catch (Exception e) {
                return ResponseEntity.ok(Collections.emptyList());
            }
        }
        if (phone != null && !phone.isBlank()) {
            return ResponseEntity.ok(orderService.getOrdersByCustomerPhone(phone.trim(), user));
        }
        return ResponseEntity.ok(Collections.emptyList());
    }

    /**
     * Get logged-in user's orders.
     */
    @GetMapping("/my")
    public ResponseEntity<List<OrderResponse>> getMyOrders(@AuthenticationPrincipal User user) {
        if (user == null) {
            return ResponseEntity.status(401).build();
        }
        return ResponseEntity.ok(orderService.getOrdersByBuyer(user.getId()));
    }
}
