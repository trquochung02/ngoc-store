package com.ngocstore.controller;

import com.ngocstore.entity.Category;
import com.ngocstore.repository.CategoryRepository;
import com.ngocstore.service.RedisCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryRepository categoryRepository;
    private final RedisCacheService redisCacheService;

    @GetMapping
    public ResponseEntity<List<Category>> getAllCategories() {
        List<Category> cached = redisCacheService.getCachedCategories();
        if (cached != null) {
            return ResponseEntity.ok(cached);
        }
        List<Category> fresh = categoryRepository.findAll();
        redisCacheService.cacheCategories(fresh);
        return ResponseEntity.ok(fresh);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Category> createCategory(@RequestBody Category category) {
        if (category.getName() == null || category.getName().isBlank()) {
            throw new IllegalArgumentException("Tên danh mục không được để trống!");
        }
        Category saved = categoryRepository.save(category);
        redisCacheService.evictCategories();
        return ResponseEntity.ok(saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Category> updateCategory(@PathVariable Long id, @RequestBody Category req) {
        Category cat = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Danh mục không tồn tại!"));
        if (req.getName() != null && !req.getName().isBlank()) cat.setName(req.getName().trim());
        if (req.getDescription() != null) cat.setDescription(req.getDescription());
        if (req.getImageUrl() != null) cat.setImageUrl(req.getImageUrl());
        Category saved = categoryRepository.save(cat);
        redisCacheService.evictCategories();
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> deleteCategory(@PathVariable Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new IllegalArgumentException("Danh mục không tồn tại!");
        }
        try {
            categoryRepository.deleteById(id);
            redisCacheService.evictCategories();
            return ResponseEntity.ok(Map.of("message", "Đã xóa danh mục thành công!"));
        } catch (Exception ex) {
            throw new IllegalArgumentException("Không thể xóa danh mục đang chứa sản phẩm! Hãy chuyển sản phẩm sang danh mục khác trước.");
        }
    }
}
