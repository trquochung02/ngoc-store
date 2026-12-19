package com.ngocstore.controller;

import com.ngocstore.dto.BankTransactionDto;
import com.ngocstore.dto.OrderResponse;
import com.ngocstore.dto.ProductResponse;
import com.ngocstore.dto.UserDto;
import com.ngocstore.entity.PaymentStatus;
import com.ngocstore.entity.Role;
import com.ngocstore.entity.User;
import com.ngocstore.repository.BankTransactionRepository;
import com.ngocstore.repository.OrderRepository;
import com.ngocstore.repository.ProductRepository;
import com.ngocstore.repository.UserRepository;
import com.ngocstore.service.OrderEventProducer;
import com.ngocstore.service.OrderService;
import com.ngocstore.service.ProductService;
import com.ngocstore.service.RedisCacheService;
import com.ngocstore.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final ProductService productService;
    private final OrderService orderService;
    private final BankTransactionRepository bankTransactionRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final RedisCacheService redisCacheService;
    private final OrderEventProducer orderEventProducer;

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboardStats() {
        BigDecimal totalPlatformRevenue = orderRepository.sumTotalAmountByStatus(PaymentStatus.PAID);
        long totalOrders = orderRepository.count();
        long paidOrders = orderRepository.countByPaymentStatus(PaymentStatus.PAID);
        long pendingOrders = orderRepository.countByPaymentStatusIn(
                List.of(PaymentStatus.PENDING, PaymentStatus.PARTIAL));
        long totalProducts = productRepository.countByStatusNot("DELETED");
        long totalUsers = userRepository.count();
        long salersCount = userRepository.countByRole(Role.SALER);
        long buyersCount = userRepository.countByRole(Role.BUYER);

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalRevenue", totalPlatformRevenue != null ? totalPlatformRevenue : BigDecimal.ZERO);
        stats.put("totalOrders", totalOrders);
        stats.put("paidOrders", paidOrders);
        stats.put("pendingOrders", pendingOrders);
        stats.put("totalProducts", totalProducts);
        stats.put("totalUsers", totalUsers);
        stats.put("salersCount", salersCount);
        stats.put("buyersCount", buyersCount);

        return ResponseEntity.ok(stats);
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserDto>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @PutMapping("/users/{userId}/toggle-status")
    public ResponseEntity<UserDto> toggleUserStatus(@PathVariable Long userId) {
        return ResponseEntity.ok(userService.toggleUserStatus(userId));
    }

    @GetMapping("/products")
    public ResponseEntity<List<ProductResponse>> getAllProducts() {
        return ResponseEntity.ok(productService.getAllProductsAdmin());
    }

    @PutMapping("/products/{productId}/status")
    public ResponseEntity<ProductResponse> updateProductStatus(
            @PathVariable Long productId,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(productService.updateProductStatusAdmin(productId, body.get("status")));
    }

    @DeleteMapping("/products/{productId}")
    public ResponseEntity<Map<String, String>> deleteProduct(
            @AuthenticationPrincipal User admin,
            @PathVariable Long productId) {
        productService.deleteProduct(admin.getId(), productId);
        return ResponseEntity.ok(Map.of("message", "Đã xóa sản phẩm thành công!"));
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderResponse>> getAllOrders() {
        return ResponseEntity.ok(orderService.getAllOrdersAdmin());
    }

    @GetMapping("/transactions")
    @Transactional(readOnly = true)
    public ResponseEntity<List<BankTransactionDto>> getAllTransactions() {
        return ResponseEntity.ok(bankTransactionRepository.findAllByOrderByTransactionTimeDesc().stream()
                .map(BankTransactionDto::fromEntity)
                .collect(Collectors.toList()));
    }

    @GetMapping("/infra-status")
    public ResponseEntity<Map<String, Object>> getInfraStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("mysql", Map.of("status", "UP", "products", productRepository.count(), "orders", orderRepository.count()));
        status.put("redis", redisCacheService.getHealthStatus());
        status.put("kafka", orderEventProducer.getHealthStatus());
        return ResponseEntity.ok(status);
    }

    @PostMapping("/cache/clear")
    public ResponseEntity<Map<String, Object>> clearRedisCache() {
        long removed = redisCacheService.clearAllAppCaches();
        return ResponseEntity.ok(Map.of(
                "clearedKeys", removed,
                "message", "Đã xóa " + removed + " key cache trên Redis (giữ nguyên khóa chống trùng Webhook)."
        ));
    }
}
