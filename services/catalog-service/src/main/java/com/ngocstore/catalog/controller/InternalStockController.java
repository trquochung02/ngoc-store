package com.ngocstore.catalog.controller;

import com.ngocstore.catalog.dto.StockOperationRequest;
import com.ngocstore.catalog.repository.CategoryRepository;
import com.ngocstore.catalog.repository.ProductRepository;
import com.ngocstore.catalog.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Internal service-to-service endpoints consumed by order-service & auth-service.
 * Protected by shared X-Internal-Secret header and blocked externally by Nginx API Gateway.
 */
@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class InternalStockController {

    private final CatalogService catalogService;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Value("${app.internal.secret:NGOC_INTERNAL_MS_SECRET_2026}")
    private String internalSecret;

    private void verifySecret(String header) {
        if (header == null || !internalSecret.equals(header.trim())) {
            throw new SecurityException("Unauthorized internal microservice call!");
        }
    }

    @PostMapping("/stock/reserve")
    public ResponseEntity<List<StockOperationRequest.ReservedItemSnapshot>> reserveStock(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @RequestBody StockOperationRequest request) {
        verifySecret(secret);
        return ResponseEntity.ok(catalogService.reserveStock(request));
    }

    @PostMapping("/stock/restore")
    public ResponseEntity<Map<String, String>> restoreStock(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @RequestBody StockOperationRequest request) {
        verifySecret(secret);
        catalogService.restoreStock(request);
        return ResponseEntity.ok(Map.of("status", "RESTORED"));
    }

    @GetMapping("/stats/saler/{salerId}")
    public ResponseEntity<Map<String, Object>> getSalerStats(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @PathVariable Long salerId) {
        verifySecret(secret);
        return ResponseEntity.ok(Map.of(
                "totalProducts", productRepository.countBySalerIdAndStatusNot(salerId, "DELETED")
        ));
    }

    @GetMapping("/stats/admin")
    public ResponseEntity<Map<String, Object>> getAdminStats(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret) {
        verifySecret(secret);
        return ResponseEntity.ok(Map.of(
                "totalProducts", productRepository.countByStatusNot("DELETED"),
                "totalCategories", categoryRepository.count()
        ));
    }
}
