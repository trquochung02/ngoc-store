package com.ngocstore.catalog.controller;

import com.ngocstore.catalog.dto.ProductResponse;
import com.ngocstore.catalog.security.UserPrincipal;
import com.ngocstore.catalog.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/products")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminCatalogController {

    private final CatalogService catalogService;

    @GetMapping
    public ResponseEntity<List<ProductResponse>> getAllProducts() {
        return ResponseEntity.ok(catalogService.getAllProductsAdmin());
    }

    @PutMapping("/{productId}/status")
    public ResponseEntity<ProductResponse> updateProductStatus(
            @PathVariable Long productId,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(catalogService.updateProductStatusAdmin(productId, body.get("status")));
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Map<String, String>> deleteProduct(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long productId) {
        catalogService.deleteProduct(admin, productId);
        return ResponseEntity.ok(Map.of("message", "Đã xóa sản phẩm thành công!"));
    }
}
