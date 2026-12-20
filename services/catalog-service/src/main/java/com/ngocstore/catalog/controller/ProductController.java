package com.ngocstore.catalog.controller;

import com.ngocstore.catalog.dto.ProductResponse;
import com.ngocstore.catalog.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final CatalogService catalogService;

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(catalogService.getHealthStatus());
    }

    @GetMapping
    public ResponseEntity<List<ProductResponse>> getProducts(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long salerId,
            @RequestParam(required = false) String bangleType,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String wristSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "featured") String sort) {
        return ResponseEntity.ok(catalogService.searchCatalog(
                categoryId, salerId, bangleType, minPrice, maxPrice, wristSize, keyword, sort));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(catalogService.getProductById(id));
    }
}
