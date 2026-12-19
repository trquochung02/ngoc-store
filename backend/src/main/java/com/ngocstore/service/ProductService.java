package com.ngocstore.service;

import com.ngocstore.dto.ProductRequest;
import com.ngocstore.dto.ProductResponse;
import com.ngocstore.entity.Category;
import com.ngocstore.entity.Product;
import com.ngocstore.entity.ProductImage;
import com.ngocstore.entity.Role;
import com.ngocstore.entity.User;
import com.ngocstore.repository.CategoryRepository;
import com.ngocstore.repository.OrderItemRepository;
import com.ngocstore.repository.ProductRepository;
import com.ngocstore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final RedisCacheService redisCacheService;

    public List<ProductResponse> getAllActiveProducts() {
        return productRepository.findByStatusInOrderByFeaturedDescCreatedAtDesc(List.of("ACTIVE", "SOLD_OUT")).stream()
                .map(ProductResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<ProductResponse> searchCatalog(
            Long categoryId,
            Long salerId,
            String bangleType,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String wristSize,
            String keyword,
            String sort
    ) {
        String cleanKw = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        String cleanBangle = (bangleType != null && !bangleType.isBlank()) ? bangleType.trim() : null;
        String cleanWrist = (wristSize != null && !wristSize.isBlank()) ? wristSize.trim() : null;

        String cacheKey = String.format("%s|%s|%s|%s|%s|%s|%s|%s",
                categoryId, salerId, cleanBangle, minPrice, maxPrice, cleanWrist, cleanKw, sort);
        List<ProductResponse> cached = redisCacheService.getCachedCatalog(cacheKey);
        if (cached != null) {
            return cached;
        }

        List<Product> results = productRepository.searchCatalog(
                categoryId, salerId, cleanBangle, minPrice, maxPrice, cleanWrist, cleanKw
        );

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
        redisCacheService.cacheCatalog(cacheKey, mapped);
        return mapped;
    }

    public ProductResponse getProductById(Long id) {
        ProductResponse cached = redisCacheService.getCachedProduct(id);
        if (cached != null) {
            return cached;
        }
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm có mã: " + id));
        if ("DELETED".equalsIgnoreCase(product.getStatus())) {
            throw new IllegalArgumentException("Sản phẩm này đã ngừng kinh doanh!");
        }
        ProductResponse response = ProductResponse.fromEntity(product);
        redisCacheService.cacheProduct(id, response);
        return response;
    }

    public List<ProductResponse> getProductsBySaler(Long salerId) {
        return productRepository.findBySaler_IdAndStatusNotOrderByCreatedAtDesc(salerId, "DELETED").stream()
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
    public ProductResponse createProduct(Long salerId, ProductRequest req) {
        User saler = userRepository.findById(salerId)
                .orElseThrow(() -> new IllegalArgumentException("Người bán không tồn tại!"));

        if (req.getName() == null || req.getName().isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập tên tác phẩm ngọc!");
        }
        if (req.getPrice() == null || req.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Giá bán phải lớn hơn 0!");
        }

        Category category = null;
        if (req.getCategoryId() != null) {
            category = categoryRepository.findById(req.getCategoryId()).orElse(null);
        }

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
                .saler(saler)
                .category(category)
                .images(new ArrayList<>())
                .build();

        if (req.getImageUrls() != null && !req.getImageUrls().isEmpty()) {
            boolean first = true;
            for (String url : req.getImageUrls()) {
                if (url != null && !url.isBlank()) {
                    ProductImage img = ProductImage.builder()
                            .product(product)
                            .imageUrl(url.trim())
                            .isPrimary(first)
                            .build();
                    product.getImages().add(img);
                    first = false;
                }
            }
        }

        product = productRepository.save(product);
        redisCacheService.evictCatalogAndProducts();
        return ProductResponse.fromEntity(product);
    }

    @Transactional
    public ProductResponse updateProduct(Long salerId, Long productId, ProductRequest req) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại!"));

        if (!product.getSaler().getId().equals(salerId)) {
            User current = userRepository.findById(salerId).orElse(null);
            if (current == null || current.getRole() != Role.ADMIN) {
                throw new SecurityException("Bạn không có quyền chỉnh sửa sản phẩm của cửa hàng khác!");
            }
        }

        if (req.getName() != null) product.setName(req.getName().trim());
        if (req.getDescription() != null) product.setDescription(req.getDescription());
        if (req.getPrice() != null) product.setPrice(req.getPrice());
        if (req.getStock() != null) {
            product.setStock(Math.max(0, req.getStock()));
            if (product.getStock() > 0 && "SOLD_OUT".equals(product.getStatus())) {
                product.setStatus("ACTIVE");
            } else if (product.getStock() == 0 && "ACTIVE".equals(product.getStatus())) {
                product.setStatus("SOLD_OUT");
            }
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
            Category category = categoryRepository.findById(req.getCategoryId()).orElse(null);
            product.setCategory(category);
        }

        if (req.getImageUrls() != null) {
            product.getImages().clear();
            boolean first = true;
            for (String url : req.getImageUrls()) {
                if (url != null && !url.isBlank()) {
                    ProductImage img = ProductImage.builder()
                            .product(product)
                            .imageUrl(url.trim())
                            .isPrimary(first)
                            .build();
                    product.getImages().add(img);
                    first = false;
                }
            }
        }

        product = productRepository.save(product);
        redisCacheService.evictCatalogAndProducts();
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
        redisCacheService.evictCatalogAndProducts();
        return saved;
    }

    @Transactional
    public void deleteProduct(Long salerId, Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại!"));

        if (!product.getSaler().getId().equals(salerId)) {
            User current = userRepository.findById(salerId).orElse(null);
            if (current == null || current.getRole() != Role.ADMIN) {
                throw new SecurityException("Bạn không có quyền xóa sản phẩm của cửa hàng khác!");
            }
        }

        // Soft-delete if product is referenced in historical orders to avoid FK violation
        if (orderItemRepository.existsByProduct_Id(productId)) {
            product.setStatus("DELETED");
            product.setStock(0);
            productRepository.save(product);
        } else {
            productRepository.delete(product);
        }
        redisCacheService.evictCatalogAndProducts();
    }
}
