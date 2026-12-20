package com.ngocstore.catalog.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ngocstore.catalog.dto.ProductResponse;
import com.ngocstore.catalog.entity.Category;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Set;

@Service
@Slf4j
public class CatalogCacheService {
    private static final String CATEGORIES_KEY = "ngoc:categories:all";
    private static final String PRODUCT_PREFIX = "ngoc:product:";
    private static final String CATALOG_PREFIX = "ngoc:catalog:";

    @Value("${app.redis.enabled:false}")
    private boolean redisEnabled;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public CatalogCacheService(
            @Autowired(required = false) StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    private boolean isReady() {
        return redisEnabled && redisTemplate != null;
    }

    public List<Category> getCachedCategories() {
        return readJson(CATEGORIES_KEY, new TypeReference<>() {});
    }

    public void cacheCategories(List<Category> list) {
        writeJson(CATEGORIES_KEY, list, Duration.ofMinutes(10));
    }

    public void evictCategories() {
        if (!isReady()) return;
        try { redisTemplate.delete(CATEGORIES_KEY); } catch (Exception ignored) {}
    }

    public ProductResponse getCachedProduct(Long id) {
        return readJson(PRODUCT_PREFIX + id, new TypeReference<>() {});
    }

    public void cacheProduct(Long id, ProductResponse dto) {
        writeJson(PRODUCT_PREFIX + id, dto, Duration.ofMinutes(3));
    }

    public List<ProductResponse> getCachedCatalog(String key) {
        return readJson(CATALOG_PREFIX + key, new TypeReference<>() {});
    }

    public void cacheCatalog(String key, List<ProductResponse> list) {
        writeJson(CATALOG_PREFIX + key, list, Duration.ofMinutes(2));
    }

    public void evictCatalogAndProducts() {
        if (!isReady()) return;
        try {
            Set<String> cKeys = redisTemplate.keys(CATALOG_PREFIX + "*");
            if (cKeys != null && !cKeys.isEmpty()) redisTemplate.delete(cKeys);
            Set<String> pKeys = redisTemplate.keys(PRODUCT_PREFIX + "*");
            if (pKeys != null && !pKeys.isEmpty()) redisTemplate.delete(pKeys);
        } catch (Exception e) {
            log.warn("Catalog Redis evict failed: {}", e.getMessage());
        }
    }

    private <T> T readJson(String key, TypeReference<T> ref) {
        if (!isReady()) return null;
        try {
            String raw = redisTemplate.opsForValue().get(key);
            return raw != null ? objectMapper.readValue(raw, ref) : null;
        } catch (Exception e) {
            return null;
        }
    }

    private void writeJson(String key, Object val, Duration ttl) {
        if (!isReady() || val == null) return;
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(val), ttl);
        } catch (Exception ignored) {}
    }
}
