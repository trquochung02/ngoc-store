package com.ngocstore.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ngocstore.dto.OrderResponse;
import com.ngocstore.dto.ProductResponse;
import com.ngocstore.entity.Category;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Resilient Redis caching & fast atomic idempotency service.
 * Gracefully degrades to MySQL if Redis is disabled or temporarily unreachable.
 */
@Service
@Slf4j
public class RedisCacheService {

    private static final String PREFIX = "ngoc:";
    private static final String CATEGORIES_KEY = PREFIX + "categories:all";
    private static final String PRODUCT_PREFIX = PREFIX + "product:";
    private static final String CATALOG_PREFIX = PREFIX + "catalog:";
    private static final String ORDER_STATUS_PREFIX = PREFIX + "order:status:";
    private static final String WEBHOOK_DEDUP_PREFIX = PREFIX + "webhook:ref:";
    private static final String USER_REVOKED_PREFIX = PREFIX + "user:revoked:";

    @Value("${app.redis.enabled:false}")
    private boolean redisEnabled;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisCacheService(
            @Autowired(required = false) StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public boolean isReady() {
        return redisEnabled && redisTemplate != null;
    }

    // ---- Categories Cache (TTL 10m) ----
    public List<Category> getCachedCategories() {
        return readJson(CATEGORIES_KEY, new TypeReference<List<Category>>() {});
    }

    public void cacheCategories(List<Category> categories) {
        writeJson(CATEGORIES_KEY, categories, Duration.ofMinutes(10));
    }

    public void evictCategories() {
        deleteKey(CATEGORIES_KEY);
    }

    // ---- Product Detail & Catalog Cache (TTL 3m) ----
    public ProductResponse getCachedProduct(Long id) {
        return readJson(PRODUCT_PREFIX + id, new TypeReference<ProductResponse>() {});
    }

    public void cacheProduct(Long id, ProductResponse product) {
        writeJson(PRODUCT_PREFIX + id, product, Duration.ofMinutes(3));
    }

    public List<ProductResponse> getCachedCatalog(String filterKey) {
        return readJson(CATALOG_PREFIX + filterKey, new TypeReference<List<ProductResponse>>() {});
    }

    public void cacheCatalog(String filterKey, List<ProductResponse> products) {
        writeJson(CATALOG_PREFIX + filterKey, products, Duration.ofMinutes(2));
    }

    public void evictCatalogAndProducts() {
        if (!isReady()) return;
        try {
            Set<String> catKeys = redisTemplate.keys(CATALOG_PREFIX + "*");
            if (catKeys != null && !catKeys.isEmpty()) redisTemplate.delete(catKeys);
            Set<String> prodKeys = redisTemplate.keys(PRODUCT_PREFIX + "*");
            if (prodKeys != null && !prodKeys.isEmpty()) redisTemplate.delete(prodKeys);
        } catch (Exception e) {
            log.warn("Redis evict catalog failed: {}", e.getMessage());
        }
    }

    // ---- Fast Order Payment Status Polling Cache (TTL 20s) ----
    public OrderResponse getCachedOrderStatus(String orderCode) {
        return readJson(ORDER_STATUS_PREFIX + orderCode.toUpperCase(), new TypeReference<OrderResponse>() {});
    }

    public void cacheOrderStatus(String orderCode, OrderResponse order) {
        writeJson(ORDER_STATUS_PREFIX + orderCode.toUpperCase(), order, Duration.ofSeconds(20));
    }

    public void evictOrderStatus(String orderCode) {
        if (orderCode != null) {
            deleteKey(ORDER_STATUS_PREFIX + orderCode.toUpperCase());
        }
    }

    public long clearAllAppCaches() {
        if (!isReady()) return 0;
        try {
            Set<String> keys = redisTemplate.keys(PREFIX + "*");
            if (keys == null || keys.isEmpty()) return 0;
            // Preserve active webhook deduplication & user revocation keys so clearing cache never weakens security!
            List<String> safeToDelete = keys.stream()
                    .filter(k -> !k.startsWith(WEBHOOK_DEDUP_PREFIX) && !k.startsWith(USER_REVOKED_PREFIX))
                    .toList();
            if (!safeToDelete.isEmpty()) {
                redisTemplate.delete(safeToDelete);
            }
            return safeToDelete.size();
        } catch (Exception e) {
            log.warn("Redis clearAllAppCaches failed: {}", e.getMessage());
            return 0;
        }
    }

    // ---- Cross-Microservice Instant JWT Revocation (TTL 24h) ----
    public void setUserRevoked(Long userId, boolean revoked) {
        if (!isReady() || userId == null) return;
        String key = USER_REVOKED_PREFIX + userId;
        try {
            if (revoked) {
                redisTemplate.opsForValue().set(key, "1", Duration.ofHours(24));
            } else {
                redisTemplate.delete(key);
            }
        } catch (Exception e) {
            log.warn("Redis setUserRevoked failed for userId={}: {}", userId, e.getMessage());
        }
    }

    // ---- Fast Atomic Webhook Deduplication (SETNX TTL 24h) ----
    public boolean markWebhookRefIfAbsent(String referenceNumber) {
        if (!isReady() || referenceNumber == null || referenceNumber.isBlank()) {
            return true; // fall back to DB check
        }
        try {
            Boolean acquired = redisTemplate.opsForValue()
                    .setIfAbsent(WEBHOOK_DEDUP_PREFIX + referenceNumber.trim(), "1", Duration.ofHours(24));
            return Boolean.TRUE.equals(acquired);
        } catch (Exception e) {
            log.warn("Redis SETNX dedup fallback to DB: {}", e.getMessage());
            return true;
        }
    }

    // ---- Health & Telemetry for Admin Dashboard ----
    public Map<String, Object> getHealthStatus() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("enabled", redisEnabled);
        if (!isReady()) {
            info.put("status", "DISABLED");
            return info;
        }
        try (var conn = redisTemplate.getConnectionFactory().getConnection()) {
            long start = System.currentTimeMillis();
            String pong = conn.ping();
            long latencyMs = System.currentTimeMillis() - start;
            Set<String> keys = redisTemplate.keys(PREFIX + "*");
            info.put("status", "PONG".equalsIgnoreCase(pong) ? "UP" : pong);
            info.put("latencyMs", latencyMs);
            info.put("cachedKeys", keys != null ? keys.size() : 0);
        } catch (Exception e) {
            info.put("status", "DOWN");
            info.put("error", e.getMessage());
        }
        return info;
    }

    private <T> T readJson(String key, TypeReference<T> typeRef) {
        if (!isReady()) return null;
        try {
            String raw = redisTemplate.opsForValue().get(key);
            if (raw == null) return null;
            return objectMapper.readValue(raw, typeRef);
        } catch (Exception e) {
            log.warn("Redis read failed for key={}: {}", key, e.getMessage());
            return null;
        }
    }

    private void writeJson(String key, Object value, Duration ttl) {
        if (!isReady() || value == null) return;
        try {
            String raw = objectMapper.writeValueAsString(value);
            redisTemplate.opsForValue().set(key, raw, ttl);
        } catch (Exception e) {
            log.warn("Redis write failed for key={}: {}", key, e.getMessage());
        }
    }

    private void deleteKey(String key) {
        if (!isReady()) return;
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.warn("Redis delete failed for key={}: {}", key, e.getMessage());
        }
    }
}
