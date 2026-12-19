package com.ngocstore.repository;

import com.ngocstore.entity.Order;
import com.ngocstore.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderCode(String orderCode);
    boolean existsByOrderCode(String orderCode);
    List<Order> findByBuyer_IdOrderByCreatedAtDesc(Long buyerId);
    List<Order> findByCustomerPhoneOrderByCreatedAtDesc(String customerPhone);
    List<Order> findBySaler_IdOrderByCreatedAtDesc(Long salerId);
    List<Order> findAllByOrderByCreatedAtDesc();
    List<Order> findByPaymentStatusInAndExpiresAtBefore(List<PaymentStatus> statuses, LocalDateTime cutoff);

    // Lightweight SQL aggregate queries (avoid loading full Order graphs into JVM RAM for stats)
    long countBySaler_Id(Long salerId);
    long countBySaler_IdAndPaymentStatus(Long salerId, PaymentStatus status);
    long countBySaler_IdAndPaymentStatusIn(Long salerId, Collection<PaymentStatus> statuses);
    long countByPaymentStatus(PaymentStatus status);
    long countByPaymentStatusIn(Collection<PaymentStatus> statuses);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.saler.id = :salerId AND o.paymentStatus = :status")
    BigDecimal sumTotalAmountBySalerAndStatus(@Param("salerId") Long salerId, @Param("status") PaymentStatus status);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.paymentStatus = :status")
    BigDecimal sumTotalAmountByStatus(@Param("status") PaymentStatus status);
}
