package com.ngocstore.order.controller;

import com.ngocstore.order.dto.OrderDtos;
import com.ngocstore.order.entity.ShippingStatus;
import com.ngocstore.order.security.StatelessJwtFilter;
import com.ngocstore.order.service.OrderDomainService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class OrderController {

    private final OrderDomainService orderService;

    @Value("${app.internal.secret:NGOC_INTERNAL_MS_SECRET_2026}")
    private String internalSecret;

    @GetMapping("/api/orders/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(orderService.getHealthStatus());
    }

    @PostMapping("/api/orders/checkout")
    public ResponseEntity<OrderDtos.CheckoutResponse> checkout(
            @RequestBody OrderDtos.OrderCheckoutRequest req,
            @AuthenticationPrincipal StatelessJwtFilter.UserPrincipal user) {
        if (user != null && req.getBuyerId() == null) req.setBuyerId(user.getId());
        return ResponseEntity.ok(orderService.checkout(req));
    }

    @GetMapping("/api/orders/code/{orderCode}")
    public ResponseEntity<OrderDtos.OrderResponse> getByCode(@PathVariable String orderCode) {
        return ResponseEntity.ok(orderService.getOrderByCode(orderCode));
    }

    @GetMapping("/api/orders/status/{orderCode}")
    public ResponseEntity<OrderDtos.OrderResponse> getStatus(@PathVariable String orderCode) {
        return ResponseEntity.ok(orderService.getOrderStatus(orderCode));
    }

    @GetMapping("/api/orders/track")
    public ResponseEntity<List<OrderDtos.OrderResponse>> track(
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String orderCode,
            @AuthenticationPrincipal StatelessJwtFilter.UserPrincipal user) {
        if (orderCode != null && !orderCode.isBlank()) {
            try { return ResponseEntity.ok(Collections.singletonList(orderService.getOrderByCode(orderCode.trim()))); }
            catch (Exception e) { return ResponseEntity.ok(Collections.emptyList()); }
        }
        if (phone != null && !phone.isBlank()) {
            return ResponseEntity.ok(orderService.getOrdersByCustomerPhone(phone.trim(), user));
        }
        return ResponseEntity.ok(Collections.emptyList());
    }

    @GetMapping("/api/orders/my")
    public ResponseEntity<List<OrderDtos.OrderResponse>> getMyOrders(
            @AuthenticationPrincipal StatelessJwtFilter.UserPrincipal user) {
        if (user == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(orderService.getOrdersByBuyer(user.getId()));
    }

    // ---- Saler Endpoints ----
    @GetMapping("/api/saler/orders")
    @PreAuthorize("hasAnyRole('SALER', 'ADMIN')")
    public ResponseEntity<List<OrderDtos.OrderResponse>> salerOrders(
            @AuthenticationPrincipal StatelessJwtFilter.UserPrincipal user) {
        return ResponseEntity.ok(orderService.getOrdersBySaler(user.getId()));
    }

    @PutMapping("/api/saler/orders/{orderId}/shipping")
    @PreAuthorize("hasAnyRole('SALER', 'ADMIN')")
    public ResponseEntity<OrderDtos.OrderResponse> updateShipping(
            @AuthenticationPrincipal StatelessJwtFilter.UserPrincipal user,
            @PathVariable Long orderId,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(orderService.updateShippingStatus(
                orderId, user, ShippingStatus.valueOf(body.get("status")),
                body.get("shippingCarrier"), body.get("trackingNumber")));
    }

    @GetMapping("/api/saler/statistics")
    @PreAuthorize("hasAnyRole('SALER', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> salerStats(
            @AuthenticationPrincipal StatelessJwtFilter.UserPrincipal user) {
        return ResponseEntity.ok(orderService.getSalerStatistics(user.getId()));
    }

    // ---- Admin Endpoints ----
    @GetMapping("/api/admin/orders")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<OrderDtos.OrderResponse>> adminOrders() {
        return ResponseEntity.ok(orderService.getAllOrdersAdmin());
    }

    @GetMapping("/api/admin/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> adminDashboard() {
        return ResponseEntity.ok(orderService.getAdminDashboardStats());
    }

    // ---- Internal Endpoints for payment-service ----
    @GetMapping("/internal/orders/code/{orderCode}")
    public ResponseEntity<OrderDtos.OrderResponse> internalGetByCode(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @PathVariable String orderCode) {
        verifySecret(secret);
        return ResponseEntity.ok(orderService.getOrderByCode(orderCode));
    }

    @PostMapping("/internal/orders/reconcile")
    public ResponseEntity<Map<String, Object>> internalReconcile(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @RequestBody Map<String, Object> body) {
        verifySecret(secret);
        String orderCode = String.valueOf(body.get("orderCode"));
        BigDecimal amount = new BigDecimal(String.valueOf(body.get("amount")));
        String receivedAccount = body.get("receivedAccount") != null ? String.valueOf(body.get("receivedAccount")) : null;
        String refNo = body.get("referenceNumber") != null ? String.valueOf(body.get("referenceNumber")) : "REF";
        return ResponseEntity.ok(orderService.reconcilePayment(orderCode, amount, receivedAccount, refNo));
    }

    private void verifySecret(String header) {
        if (header == null || !internalSecret.equals(header.trim())) {
            throw new SecurityException("Unauthorized internal microservice call!");
        }
    }
}
