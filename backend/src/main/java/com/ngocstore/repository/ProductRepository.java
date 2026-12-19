package com.ngocstore.repository;

import com.ngocstore.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByStatus(String status);
    List<Product> findByStatusInOrderByFeaturedDescCreatedAtDesc(List<String> statuses);
    List<Product> findByCategory_IdAndStatus(Long categoryId, String status);
    List<Product> findBySaler_Id(Long salerId);
    List<Product> findBySaler_IdAndStatusNotOrderByCreatedAtDesc(Long salerId, String status);
    List<Product> findBySaler_IdAndStatus(Long salerId, String status);
    long countBySaler_IdAndStatusNot(Long salerId, String status);
    long countByStatusNot(String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT p FROM Product p WHERE p.status IN ('ACTIVE', 'SOLD_OUT') " +
           "AND (:categoryId IS NULL OR p.category.id = :categoryId) " +
           "AND (:salerId IS NULL OR p.saler.id = :salerId) " +
           "AND (:bangleType IS NULL OR :bangleType = '' OR UPPER(p.bangleType) = UPPER(:bangleType)) " +
           "AND (:minPrice IS NULL OR p.price >= :minPrice) " +
           "AND (:maxPrice IS NULL OR p.price <= :maxPrice) " +
           "AND (:wristSize IS NULL OR :wristSize = '' OR LOWER(p.wristSize) LIKE LOWER(CONCAT('%', :wristSize, '%')) OR LOWER(p.dimensions) LIKE LOWER(CONCAT('%', :wristSize, '%'))) " +
           "AND (:kw IS NULL OR :kw = '' OR " +
           "     LOWER(p.name) LIKE LOWER(CONCAT('%', :kw, '%')) OR " +
           "     LOWER(p.description) LIKE LOWER(CONCAT('%', :kw, '%')) OR " +
           "     LOWER(p.gemType) LIKE LOWER(CONCAT('%', :kw, '%')) OR " +
           "     LOWER(p.origin) LIKE LOWER(CONCAT('%', :kw, '%')) OR " +
           "     LOWER(p.color) LIKE LOWER(CONCAT('%', :kw, '%')) OR " +
           "     LOWER(p.bangleType) LIKE LOWER(CONCAT('%', :kw, '%')) OR " +
           "     LOWER(p.saler.shopName) LIKE LOWER(CONCAT('%', :kw, '%')))")
    List<Product> searchCatalog(
            @Param("categoryId") Long categoryId,
            @Param("salerId") Long salerId,
            @Param("bangleType") String bangleType,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("wristSize") String wristSize,
            @Param("kw") String keyword
    );
}
