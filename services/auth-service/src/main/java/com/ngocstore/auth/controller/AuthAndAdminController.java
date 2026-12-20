package com.ngocstore.auth.controller;

import com.ngocstore.auth.dto.AuthDtos;
import com.ngocstore.auth.dto.UserDto;
import com.ngocstore.auth.entity.User;
import com.ngocstore.auth.service.AuthUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequiredArgsConstructor
public class AuthAndAdminController {

    private final AuthUserService userService;

    @Value("${app.internal.secret:NGOC_INTERNAL_MS_SECRET_2026}")
    private String internalSecret;

    @Value("${app.services.catalog-url:}")
    private String catalogUrl;
    @Value("${app.services.payment-url:}")
    private String paymentUrl;
    @Value("${app.services.media-url:}")
    private String mediaUrl;
    @Value("${app.services.notification-url:}")
    private String notificationUrl;
    @Value("${app.services.order-url:}")
    private String orderUrl;

    @GetMapping("/api/auth/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> stats = new LinkedHashMap<>(userService.getUserStats());
        stats.put("service", "auth-service");
        stats.put("status", "UP");
        return ResponseEntity.ok(stats);
    }

    @PostMapping("/api/auth/register")
    public ResponseEntity<AuthDtos.AuthResponse> register(@RequestBody AuthDtos.RegisterRequest req) {
        return ResponseEntity.ok(userService.register(req));
    }

    @PostMapping("/api/auth/login")
    public ResponseEntity<AuthDtos.AuthResponse> login(@RequestBody AuthDtos.AuthRequest req) {
        return ResponseEntity.ok(userService.login(req));
    }

    @GetMapping("/api/auth/me")
    public ResponseEntity<UserDto> me(@AuthenticationPrincipal User user) {
        if (user == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(UserDto.fromEntity(user));
    }

    @PutMapping("/api/auth/profile")
    public ResponseEntity<UserDto> updateProfile(@AuthenticationPrincipal User user, @RequestBody Map<String, String> body) {
        if (user == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(userService.updateProfile(
                user.getId(), body.get("fullName"), body.get("email"), body.get("phone"), body.get("address")));
    }

    @PutMapping("/api/auth/change-password")
    public ResponseEntity<Map<String, String>> changePassword(@AuthenticationPrincipal User user, @RequestBody Map<String, String> body) {
        if (user == null) return ResponseEntity.status(401).build();
        userService.changePassword(user.getId(), body.get("currentPassword"), body.get("newPassword"));
        return ResponseEntity.ok(Map.of("message", "Đổi mật khẩu thành công!"));
    }

    @GetMapping("/api/products/salers")
    public ResponseEntity<List<Map<String, Object>>> getPublicSalers() {
        List<Map<String, Object>> shops = userService.getSalers().stream()
                .filter(u -> Boolean.TRUE.equals(u.getActive()))
                .map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("shopName", u.getShopName() != null ? u.getShopName() : u.getFullName());
                    m.put("salerName", u.getFullName());
                    m.put("address", u.getAddress());
                    return m;
                })
                .collect(Collectors.toList());
        return ResponseEntity.ok(shops);
    }

    @GetMapping("/api/saler/profile")
    @PreAuthorize("hasAnyRole('SALER', 'ADMIN')")
    public ResponseEntity<UserDto> salerProfile(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(UserDto.fromEntity(user));
    }

    @PutMapping("/api/saler/bank-config")
    @PreAuthorize("hasAnyRole('SALER', 'ADMIN')")
    public ResponseEntity<UserDto> updateBankConfig(@AuthenticationPrincipal User user, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(userService.updateBankDetails(
                user.getId(), body.get("bankName"), body.get("bankCode"),
                body.get("bankAccountNo"), body.get("bankAccountName"), body.get("shopName")));
    }

    @GetMapping("/api/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserDto>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @PutMapping("/api/admin/users/{userId}/toggle-status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDto> toggleUserStatus(@PathVariable Long userId) {
        return ResponseEntity.ok(userService.toggleUserStatus(userId));
    }

    @PostMapping("/api/admin/cache/clear")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> clearRedisCache() {
        long removed = userService.clearAllAppCaches();
        return ResponseEntity.ok(Map.of(
                "clearedKeys", removed,
                "message", "Đã xóa " + removed + " key cache trên Redis (giữ nguyên khóa chống trùng Webhook & khóa thu hồi JWT)."
        ));
    }

    @GetMapping("/api/admin/infra-status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getInfraStatus() {
        Map<String, Object> catalogHealth = probe("catalog-service", catalogUrl, "/api/products/health");
        Map<String, Object> orderHealth = probe("order-service", orderUrl, "/api/orders/health");
        Map<String, Object> paymentHealth = probe("payment-service", paymentUrl, "/api/payment/health");
        Map<String, Object> mediaHealth = probe("media-service", mediaUrl, "/api/files/health");
        Map<String, Object> notifHealth = probe("notification-service", notificationUrl, "/api/notifications/health");

        Map<String, Object> authHealth = new LinkedHashMap<>(userService.getUserStats());
        authHealth.put("service", "auth-service");
        authHealth.put("status", "UP");

        Map<String, Object> microservices = new LinkedHashMap<>();
        microservices.put("authService", authHealth);
        microservices.put("catalogService", catalogHealth);
        microservices.put("orderService", orderHealth);
        microservices.put("paymentService", paymentHealth);
        microservices.put("mediaService", mediaHealth);
        microservices.put("notificationService", notifHealth);

        Map<String, Object> mysqlInfo = new LinkedHashMap<>();
        mysqlInfo.put("status", "UP");
        mysqlInfo.put("products", catalogHealth.get("products") != null ? catalogHealth.get("products") : 0);
        mysqlInfo.put("orders", orderHealth.get("orders") != null ? orderHealth.get("orders") : 0);

        Map<String, Object> kafkaInfo = new LinkedHashMap<>();
        kafkaInfo.put("status", "UP".equals(notifHealth.get("status")) ? "UP" : "UNKNOWN");
        kafkaInfo.put("publishedEvents", orderHealth.get("publishedEvents") != null ? orderHealth.get("publishedEvents") : 0);
        kafkaInfo.put("consumedEvents", notifHealth.get("consumedEvents") != null ? notifHealth.get("consumedEvents") : 0);
        kafkaInfo.put("lastEventTopic", notifHealth.get("lastEventTopic"));

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("architecture", "FULL_MICROSERVICES");
        res.put("mysql", mysqlInfo);
        res.put("redis", userService.getRedisHealth());
        res.put("kafka", kafkaInfo);
        res.put("microservices", microservices);
        return ResponseEntity.ok(res);
    }

    // ---- Internal Service-to-Service Endpoints ----
    @GetMapping("/internal/users/{id}")
    public ResponseEntity<UserDto> getInternalUser(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @PathVariable Long id) {
        verifySecret(secret);
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @GetMapping("/internal/users/stats")
    public ResponseEntity<Map<String, Object>> getInternalUserStats(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret) {
        verifySecret(secret);
        return ResponseEntity.ok(userService.getUserStats());
    }

    private void verifySecret(String header) {
        if (header == null || !internalSecret.equals(header.trim())) {
            throw new SecurityException("Unauthorized internal microservice call!");
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> probe(String name, String baseUrl, String path) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return Map.of("service", name, "status", "UNCONFIGURED");
        }
        try {
            SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
            f.setConnectTimeout(1500);
            f.setReadTimeout(1500);
            RestTemplate rt = new RestTemplate(f);
            String clean = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
            Map<String, Object> body = rt.getForObject(clean + path, Map.class);
            return body != null ? body : Map.of("service", name, "status", "UP");
        } catch (Exception e) {
            return Map.of("service", name, "status", "DOWN");
        }
    }
}
