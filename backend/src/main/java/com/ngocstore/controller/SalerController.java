package com.ngocstore.controller;

import com.ngocstore.dto.OrderResponse;
import com.ngocstore.dto.ProductRequest;
import com.ngocstore.dto.ProductResponse;
import com.ngocstore.dto.UserDto;
import com.ngocstore.entity.PaymentStatus;
import com.ngocstore.entity.ShippingStatus;
import com.ngocstore.entity.User;
import com.ngocstore.repository.OrderRepository;
import com.ngocstore.repository.ProductRepository;
import com.ngocstore.service.OrderService;
import com.ngocstore.service.ProductService;
import com.ngocstore.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/saler")
@PreAuthorize("hasAnyRole('SALER', 'ADMIN')")
@RequiredArgsConstructor
public class SalerController {

    private final ProductService productService;
    private final OrderService orderService;
    private final UserService userService;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    @GetMapping("/profile")
    public ResponseEntity<UserDto> getProfile(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(UserDto.fromEntity(user));
    }

    @PutMapping("/bank-config")
    public ResponseEntity<UserDto> updateBankConfig(
            @AuthenticationPrincipal User user,
            @RequestBody Map<String, String> body) {

        String bankName = body.get("bankName");
        String bankCode = body.get("bankCode");
        String bankAccountNo = body.get("bankAccountNo");
        String bankAccountName = body.get("bankAccountName");
        String shopName = body.get("shopName");

        return ResponseEntity.ok(userService.updateBankDetails(user.getId(), bankName, bankCode, bankAccountNo, bankAccountName, shopName));
    }

    @GetMapping("/products")
    public ResponseEntity<List<ProductResponse>> getMyProducts(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(productService.getProductsBySaler(user.getId()));
    }

    @PostMapping("/products")
    public ResponseEntity<ProductResponse> createProduct(
            @AuthenticationPrincipal User user,
            @RequestBody ProductRequest request) {
        return ResponseEntity.ok(productService.createProduct(user.getId(), request));
    }

    @PutMapping("/products/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @AuthenticationPrincipal User user,
            @PathVariable Long id,
            @RequestBody ProductRequest request) {
        return ResponseEntity.ok(productService.updateProduct(user.getId(), id, request));
    }

    @DeleteMapping("/products/{id}")
    public ResponseEntity<Map<String, String>> deleteProduct(
            @AuthenticationPrincipal User user,
            @PathVariable Long id) {
        productService.deleteProduct(user.getId(), id);
        return ResponseEntity.ok(Map.of("message", "Đã xóa sản phẩm thành công!"));
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderResponse>> getMyOrders(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(orderService.getOrdersBySaler(user.getId()));
    }

    @PutMapping("/orders/{orderId}/shipping")
    public ResponseEntity<OrderResponse> updateShipping(
            @AuthenticationPrincipal User user,
            @PathVariable Long orderId,
            @RequestBody Map<String, String> body) {
        ShippingStatus status = ShippingStatus.valueOf(body.get("status"));
        String shippingCarrier = body.get("shippingCarrier");
        String trackingNumber = body.get("trackingNumber");
        return ResponseEntity.ok(orderService.updateShippingStatus(orderId, user, status, shippingCarrier, trackingNumber));
    }

    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getStatistics(@AuthenticationPrincipal User user) {
        Long salerId = user.getId();
        BigDecimal totalRevenue = orderRepository.sumTotalAmountBySalerAndStatus(salerId, PaymentStatus.PAID);
        long totalOrders = orderRepository.countBySaler_Id(salerId);
        long paidOrdersCount = orderRepository.countBySaler_IdAndPaymentStatus(salerId, PaymentStatus.PAID);
        long pendingOrdersCount = orderRepository.countBySaler_IdAndPaymentStatusIn(
                salerId, List.of(PaymentStatus.PENDING, PaymentStatus.PARTIAL));
        long totalProducts = productRepository.countBySaler_IdAndStatusNot(salerId, "DELETED");

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalRevenue", totalRevenue != null ? totalRevenue : BigDecimal.ZERO);
        stats.put("totalOrders", totalOrders);
        stats.put("paidOrdersCount", paidOrdersCount);
        stats.put("pendingOrdersCount", pendingOrdersCount);
        stats.put("totalProducts", totalProducts);

        return ResponseEntity.ok(stats);
    }
}
