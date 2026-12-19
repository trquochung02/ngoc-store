package com.ngocstore.controller;

import com.ngocstore.dto.ProductResponse;
import com.ngocstore.dto.UserDto;
import com.ngocstore.service.ProductService;
import com.ngocstore.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final UserService userService;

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

        return ResponseEntity.ok(productService.searchCatalog(
                categoryId, salerId, bangleType, minPrice, maxPrice, wristSize, keyword, sort
        ));
    }

    @GetMapping("/salers")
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

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }
}
