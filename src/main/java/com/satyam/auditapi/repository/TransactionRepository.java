package com.satyam.auditapi.repository;

import com.satyam.auditapi.entity.FinancialTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<FinancialTransaction, Long> {
    List<FinancialTransaction> findByOwnerEmailOrderByCreatedAtDesc(String ownerEmail);
    Optional<FinancialTransaction> findByIdempotencyKey(String idempotencyKey);
}
