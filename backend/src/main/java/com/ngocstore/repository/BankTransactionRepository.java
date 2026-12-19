package com.ngocstore.repository;

import com.ngocstore.entity.BankTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BankTransactionRepository extends JpaRepository<BankTransaction, Long> {
    List<BankTransaction> findByOrderCode(String orderCode);
    List<BankTransaction> findAllByOrderByTransactionTimeDesc();
    boolean existsByReferenceNumber(String referenceNumber);
}
