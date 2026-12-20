package com.ngocstore.catalog.service;

import com.ngocstore.catalog.dto.ProductRequest;
import com.ngocstore.catalog.dto.ProductResponse;
import com.ngocstore.catalog.dto.StockOperationRequest;
import com.ngocstore.catalog.entity.Category;
import com.ngocstore.catalog.entity.Product;
import com.ngocstore.catalog.entity.ProductImage;
import com.ngocstore.catalog.repository.CategoryRepository;
import com.ngocstore.catalog.repository.ProductRepository;
import com.ngocstore.catalog.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CatalogService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final CatalogCacheService cacheService;

    @Value("${app.services.auth-url:}")
    private String authServiceUrl;

    @Value("${app.internal.secret:NGOC_INTERNAL_MS_SECRET_2026}")
    private String internalSecret;

    public List<ProductResponse> searchCatalog(
            Long categoryId, Long salerId, String bangleType,
            BigDecimal minPrice, BigDecimal maxPrice, String wristSize,
            String keyword, String sort) {

        String cleanKw = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        String cleanBangle = (bangleType != null && !bangleType.isBlank()) ? bangleType.trim() : null;
        String cleanWrist = (wristSize != null && !wristSize.isBlank()) ? wristSize.trim() : null;

        String cacheKey = String.format("%s|%s|%s|%s|%s|%s|%s|%s",
                categoryId, salerId, cleanBangle, minPrice, maxPrice, cleanWrist, cleanKw, sort);
        List<ProductResponse> cached = cacheService.getCachedCatalog(cacheKey);
        if (cached != null) return cached;

        List<Product> results = productRepository.searchCatalog(
                categoryId, salerId, cleanBangle, minPrice, maxPrice, cleanWrist, cleanKw);

        Comparator<Product> comparator;
        if ("price_asc".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(Product::getPrice, Comparator.nullsLast(Comparator.naturalOrder()));
        } else if ("price_desc".equalsIgnoreCase(sort)) {
            comparator = Comparator.comparing(Product::getPrice, Comparator.nullsLast(Comparator.reverseOrder()));
        } else {
            comparator = Comparator
                    .comparing((Product p) -> Boolean.TRUE.equals(p.getFeatured()) ? 0 : 1)
                    .thenComparing(Product::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()));
        }

        List<ProductResponse> mapped = results.stream()
                .sorted(comparator)
                .map(ProductResponse::fromEntity)
                .collect(Collectors.toList());
        cacheService.cacheCatalog(cacheKey, mapped);
        return mapped;
    }

    public ProductResponse getProductById(Long id) {
        ProductResponse cached = cacheService.getCachedProduct(id);
        if (cached != null) return cached;
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm có mã: " + id));
        if ("DELETED".equalsIgnoreCase(product.getStatus())) {
            throw new IllegalArgumentException("Sản phẩm này đã ngừng kinh doanh!");
        }
        ProductResponse dto = ProductResponse.fromEntity(product);
        cacheService.cacheProduct(id, dto);
        return dto;
    }

    public List<ProductResponse> getProductsBySaler(Long salerId) {
        return productRepository.findBySalerIdAndStatusNotOrderByCreatedAtDesc(salerId, "DELETED").stream()
                .map(ProductResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<ProductResponse> getAllProductsAdmin() {
        return productRepository.findAll().stream()
                .filter(p -> !"DELETED".equalsIgnoreCase(p.getStatus()))
                .sorted(Comparator.comparing(Product::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(ProductResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public ProductResponse createProduct(UserPrincipal actor, ProductRequest req) {
        if (req.getName() == null || req.getName().isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập tên tác phẩm ngọc!");
        }
        if (req.getPrice() == null || req.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Giá bán phải lớn hơn 0!");
        }

        Category category = req.getCategoryId() != null
                ? categoryRepository.findById(req.getCategoryId()).orElse(null)
                : null;

        Map<String, Object> salerInfo = fetchSalerSnapshot(actor.getId(), actor.getUsername());

        int stock = req.getStock() != null ? Math.max(0, req.getStock()) : 1;
        String status = req.getStatus() != null && !req.getStatus().isBlank()
                ? req.getStatus()
                : (stock > 0 ? "ACTIVE" : "SOLD_OUT");

        Product product = Product.builder()
                .name(req.getName().trim())
                .description(req.getDescription())
                .price(req.getPrice())
                .stock(stock)
                .gemType(req.getGemType())
                .bangleType(req.getBangleType())
                .wristSize(req.getWristSize())
                .origin(req.getOrigin())
                .color(req.getColor())
                .dimensions(req.getDimensions())
                .weight(req.getWeight())
                .certification(req.getCertification())
                .videoUrl(req.getVideoUrl())
                .featured(Boolean.TRUE.equals(req.getFeatured()))
                .status(status)
                .salerId(actor.getId())
                .salerName(asStr(salerInfo.get("fullName"), actor.getUsername()))
                .salerPhone(asStr(salerInfo.get("phone"), null))
                .salerAddress(asStr(salerInfo.get("address"), null))
                .shopName(asStr(salerInfo.get("shopName"), asStr(salerInfo.get("fullName"), actor.getUsername())))
                .category(category)
                .images(new ArrayList<>())
                .build();

        if (req.getImageUrls() != null) {
            boolean first = true;
            for (String url : req.getImageUrls()) {
                if (url != null && !url.isBlank()) {
                    product.getImages().add(ProductImage.builder()
                            .product(product).imageUrl(url.trim()).isPrimary(first).build());
                    first = false;
                }
            }
        }

        product = productRepository.save(product);
        cacheService.evictCatalogAndProducts();
        return ProductResponse.fromEntity(product);
    }

    @Transactional
    public ProductResponse updateProduct(UserPrincipal actor, Long productId, ProductRequest req) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại!"));
        if (!product.getSalerId().equals(actor.getId()) && !"ADMIN".equalsIgnoreCase(actor.getRole())) {
            throw new SecurityException("Bạn không có quyền chỉnh sửa sản phẩm của cửa hàng khác!");
        }

        if (req.getName() != null) product.setName(req.getName().trim());
        if (req.getDescription() != null) product.setDescription(req.getDescription());
        if (req.getPrice() != null) product.setPrice(req.getPrice());
        if (req.getStock() != null) {
            product.setStock(Math.max(0, req.getStock()));
            if (product.getStock() > 0 && "SOLD_OUT".equals(product.getStatus())) product.setStatus("ACTIVE");
            else if (product.getStock() == 0 && "ACTIVE".equals(product.getStatus())) product.setStatus("SOLD_OUT");
        }
        if (req.getGemType() != null) product.setGemType(req.getGemType());
        if (req.getBangleType() != null) product.setBangleType(req.getBangleType());
        if (req.getWristSize() != null) product.setWristSize(req.getWristSize());
        if (req.getOrigin() != null) product.setOrigin(req.getOrigin());
        if (req.getColor() != null) product.setColor(req.getColor());
        if (req.getDimensions() != null) product.setDimensions(req.getDimensions());
        if (req.getWeight() != null) product.setWeight(req.getWeight());
        if (req.getCertification() != null) product.setCertification(req.getCertification());
        if (req.getVideoUrl() != null) product.setVideoUrl(req.getVideoUrl().isBlank() ? null : req.getVideoUrl().trim());
        if (req.getFeatured() != null) product.setFeatured(req.getFeatured());
        if (req.getStatus() != null && !req.getStatus().isBlank()) product.setStatus(req.getStatus());

        if (req.getCategoryId() != null) {
            product.setCategory(categoryRepository.findById(req.getCategoryId()).orElse(null));
        }

        if (req.getImageUrls() != null) {
            product.getImages().clear();
            boolean first = true;
            for (String url : req.getImageUrls()) {
                if (url != null && !url.isBlank()) {
                    product.getImages().add(ProductImage.builder()
                            .product(product).imageUrl(url.trim()).isPrimary(first).build());
                    first = false;
                }
            }
        }

        product = productRepository.save(product);
        cacheService.evictCatalogAndProducts();
        return ProductResponse.fromEntity(product);
    }

    @Transactional
    public ProductResponse updateProductStatusAdmin(Long productId, String status) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại!"));
        if (!List.of("ACTIVE", "HIDDEN", "SOLD_OUT", "DELETED").contains(status)) {
            throw new IllegalArgumentException("Trạng thái không hợp lệ: " + status);
        }
        product.setStatus(status);
        ProductResponse saved = ProductResponse.fromEntity(productRepository.save(product));
        cacheService.evictCatalogAndProducts();
        return saved;
    }

    @Transactional
    public void deleteProduct(UserPrincipal actor, Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại!"));
        if (!product.getSalerId().equals(actor.getId()) && !"ADMIN".equalsIgnoreCase(actor.getRole())) {
            throw new SecurityException("Bạn không có quyền xóa sản phẩm của cửa hàng khác!");
        }
        // Soft-delete preserves historical order item references across microservice boundaries
        product.setStatus("DELETED");
        product.setStock(0);
        productRepository.save(product);
        cacheService.evictCatalogAndProducts();
    }

    /**
     * Internal Pessimistic-Lock Stock Reservation called by order-service during checkout.
     */
    @Transactional
    public List<StockOperationRequest.ReservedItemSnapshot> reserveStock(StockOperationRequest req) {
        if (req == null || req.getItems() == null || req.getItems().isEmpty()) {
            throw new IllegalArgumentException("Danh sách sản phẩm giữ chỗ trống!");
        }
        // Consolidate & sort by productId to prevent deadlocks
        Map<Long, Integer> qtyByProduct = new TreeMap<>();
        for (StockOperationRequest.ItemQty item : req.getItems()) {
            if (item.getProductId() == null || item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new IllegalArgumentException("Số lượng sản phẩm không hợp lệ!");
            }
            qtyByProduct.merge(item.getProductId(), item.getQuantity(), Integer::sum);
        }

        List<StockOperationRequest.ReservedItemSnapshot> snapshots = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : qtyByProduct.entrySet()) {
            Product product = productRepository.findByIdForUpdate(entry.getKey())
                    .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại: #" + entry.getKey()));
            if ("DELETED".equalsIgnoreCase(product.getStatus()) || "HIDDEN".equalsIgnoreCase(product.getStatus())) {
                throw new IllegalArgumentException("Sản phẩm '" + product.getName() + "' hiện không mở bán!");
            }
            int available = product.getStock() != null ? product.getStock() : 0;
            if (available < entry.getValue()) {
                throw new IllegalArgumentException("Sản phẩm '" + product.getName() + "' chỉ còn " + available
                        + " tác phẩm trong kho (có thể khách khác vừa giữ chỗ thanh toán)!");
            }

            int remaining = available - entry.getValue();
            product.setStock(remaining);
            if (remaining == 0) product.setStatus("SOLD_OUT");
            productRepository.save(product);

            String primaryImg = product.getImages() != null && !product.getImages().isEmpty()
                    ? product.getImages().stream()
                        .filter(i -> Boolean.TRUE.equals(i.getIsPrimary()))
                        .findFirst().map(ProductImage::getImageUrl)
                        .orElse(product.getImages().get(0).getImageUrl())
                    : null;

            snapshots.add(StockOperationRequest.ReservedItemSnapshot.builder()
                    .productId(product.getId())
                    .productName(product.getName())
                    .productImage(primaryImg)
                    .bangleType(product.getBangleType())
                    .wristSize(product.getWristSize())
                    .quantity(entry.getValue())
                    .price(product.getPrice())
                    .salerId(product.getSalerId())
                    .salerName(product.getSalerName())
                    .shopName(product.getShopName())
                    .build());
        }

        cacheService.evictCatalogAndProducts();
        return snapshots;
    }

    /**
     * Internal Stock Restoration called by order-service on cancellation, 15-min expiry, or Saga rollback.
     */
    @Transactional
    public void restoreStock(StockOperationRequest req) {
        if (req == null || req.getItems() == null || req.getItems().isEmpty()) return;
        Map<Long, Integer> qtyByProduct = new TreeMap<>();
        for (StockOperationRequest.ItemQty item : req.getItems()) {
            if (item.getProductId() != null && item.getQuantity() != null && item.getQuantity() > 0) {
                qtyByProduct.merge(item.getProductId(), item.getQuantity(), Integer::sum);
            }
        }
        for (Map.Entry<Long, Integer> entry : qtyByProduct.entrySet()) {
            productRepository.findByIdForUpdate(entry.getKey()).ifPresent(p -> {
                int next = (p.getStock() != null ? p.getStock() : 0) + entry.getValue();
                p.setStock(next);
                if (next > 0 && "SOLD_OUT".equalsIgnoreCase(p.getStatus())) {
                    p.setStatus("ACTIVE");
                }
                productRepository.save(p);
            });
        }
        cacheService.evictCatalogAndProducts();
    }

    public Map<String, Object> getHealthStatus() {
        return Map.of(
                "service", "catalog-service",
                "status", "UP",
                "products", productRepository.countByStatusNot("DELETED"),
                "categories", categoryRepository.count()
        );
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fetchSalerSnapshot(Long salerId, String fallbackName) {
        if (authServiceUrl == null || authServiceUrl.isBlank() || salerId == null) {
            return Map.of("fullName", fallbackName != null ? fallbackName : "Saler");
        }
        try {
            SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
            f.setConnectTimeout(1500);
            f.setReadTimeout(1500);
            RestTemplate rt = new RestTemplate(f);
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Internal-Secret", internalSecret);
            String cleanBase = authServiceUrl.endsWith("/") ? authServiceUrl.substring(0, authServiceUrl.length() - 1) : authServiceUrl;
            ResponseEntity<Map> resp = rt.exchange(
                    cleanBase + "/internal/users/" + salerId,
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    Map.class);
            return resp.getBody() != null ? resp.getBody() : Map.of("fullName", fallbackName);
        } catch (Exception e) {
            log.warn("Could not enrich saler snapshot from auth-service for id={}: {}", salerId, e.getMessage());
            return Map.of("fullName", fallbackName != null ? fallbackName : "Saler");
        }
    }

    private String asStr(Object o, String fallback) {
        return (o != null && !String.valueOf(o).isBlank()) ? String.valueOf(o) : fallback;
    }
}
