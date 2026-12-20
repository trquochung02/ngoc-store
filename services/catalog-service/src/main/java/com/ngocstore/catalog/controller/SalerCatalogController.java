package com.ngocstore.catalog.controller;

import com.ngocstore.catalog.dto.ProductRequest;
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
@RequestMapping("/api/saler/products")
@PreAuthorize("hasAnyRole('SALER', 'ADMIN')")
@RequiredArgsConstructor
public class SalerCatalogController {

    private final CatalogService catalogService;

    @GetMapping
    public ResponseEntity<List<ProductResponse>> getMyProducts(@AuthenticationPrincipal UserPrincipal user) {
        return ResponseEntity.ok(catalogService.getProductsBySaler(user.getId()));
    }

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @AuthenticationPrincipal UserPrincipal user,
            @RequestBody ProductRequest request) {
        return ResponseEntity.ok(catalogService.createProduct(user, request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @AuthenticationPrincipal UserPrincipal user,
            @PathVariable Long id,
            @RequestBody ProductRequest request) {
        return ResponseEntity.ok(catalogService.updateProduct(user, id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteProduct(
            @AuthenticationPrincipal UserPrincipal user,
            @PathVariable Long id) {
        catalogService.deleteProduct(user, id);
        return ResponseEntity.ok(Map.of("message", "Đã xóa sản phẩm thành công!"));
    }
}
