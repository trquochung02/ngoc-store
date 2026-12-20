package com.ngocstore.payment.repository;

import com.ngocstore.payment.entity.BankTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, Long> {
    boolean existsByReferenceNumber(String referenceNumber);
    List<BankTransaction> findAllByOrderByTransactionTimeDesc();
}
