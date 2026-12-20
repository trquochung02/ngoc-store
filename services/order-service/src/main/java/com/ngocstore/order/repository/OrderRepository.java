package com.ngocstore.order.repository;

import com.ngocstore.order.entity.Order;
import com.ngocstore.order.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderCode(String orderCode);
    boolean existsByOrderCode(String orderCode);
    List<Order> findByCustomerPhoneOrderByCreatedAtDesc(String customerPhone);
    List<Order> findByBuyerIdOrderByCreatedAtDesc(Long buyerId);
    List<Order> findBySalerIdOrderByCreatedAtDesc(Long salerId);
    List<Order> findAllByOrderByCreatedAtDesc();
    List<Order> findByPaymentStatusInAndExpiresAtBefore(List<PaymentStatus> statuses, LocalDateTime cutoff);

    long countByPaymentStatus(PaymentStatus status);
    long countByPaymentStatusIn(List<PaymentStatus> statuses);
    long countBySalerId(Long salerId);
    long countBySalerIdAndPaymentStatus(Long salerId, PaymentStatus status);
    long countBySalerIdAndPaymentStatusIn(Long salerId, List<PaymentStatus> statuses);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.paymentStatus = :status")
    BigDecimal sumTotalAmountByStatus(@Param("status") PaymentStatus status);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.salerId = :salerId AND o.paymentStatus = :status")
    BigDecimal sumTotalAmountBySalerAndStatus(@Param("salerId") Long salerId, @Param("status") PaymentStatus status);
}
