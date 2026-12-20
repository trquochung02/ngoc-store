package com.ngocstore.catalog.repository;

import com.ngocstore.catalog.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    List<Product> findBySalerIdAndStatusNotOrderByCreatedAtDesc(Long salerId, String excludedStatus);

    long countBySalerIdAndStatusNot(Long salerId, String excludedStatus);

    long countByStatusNot(String excludedStatus);

    @Query("SELECT p FROM Product p WHERE p.status IN ('ACTIVE', 'SOLD_OUT') " +
           "AND (:categoryId IS NULL OR p.category.id = :categoryId) " +
           "AND (:salerId IS NULL OR p.salerId = :salerId) " +
           "AND (:bangleType IS NULL OR p.bangleType = :bangleType) " +
           "AND (:minPrice IS NULL OR p.price >= :minPrice) " +
           "AND (:maxPrice IS NULL OR p.price <= :maxPrice) " +
           "AND (:wristSize IS NULL OR LOWER(COALESCE(p.wristSize, '')) LIKE LOWER(CONCAT('%', :wristSize, '%'))) " +
           "AND (:keyword IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR LOWER(COALESCE(p.gemType, '')) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR LOWER(COALESCE(p.origin, '')) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR LOWER(COALESCE(p.shopName, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    List<Product> searchCatalog(
            @Param("categoryId") Long categoryId,
            @Param("salerId") Long salerId,
            @Param("bangleType") String bangleType,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("wristSize") String wristSize,
            @Param("keyword") String keyword
    );
}
