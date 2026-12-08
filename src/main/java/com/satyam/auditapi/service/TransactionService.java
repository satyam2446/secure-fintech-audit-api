package com.satyam.auditapi.service;

import com.satyam.auditapi.dto.TransactionRequest;
import com.satyam.auditapi.entity.FinancialTransaction;
import com.satyam.auditapi.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AuditLogService auditLogService;

    public TransactionService(TransactionRepository transactionRepository, AuditLogService auditLogService) {
        this.transactionRepository = transactionRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public FinancialTransaction createTransaction(String ownerEmail, TransactionRequest req, String clientIp) {
        // Idempotency check prevents duplicate payment execution on retries
        var existing = transactionRepository.findByIdempotencyKey(req.idempotencyKey());
        if (existing.isPresent()) {
            return existing.get();
        }

        FinancialTransaction tx = new FinancialTransaction(
                ownerEmail,
                req.recipientAccount(),
                req.amount(),
                req.currency().toUpperCase(),
                req.referenceNote().trim(),
                req.idempotencyKey().trim()
        );
        FinancialTransaction saved = transactionRepository.save(tx);

        String auditDetails = String.format("TX#%d amount=%s %s to=%s key=%s",
                saved.getId(), saved.getAmount().toPlainString(), saved.getCurrency(),
                saved.getRecipientAccount(), saved.getIdempotencyKey());
        auditLogService.recordEvent(ownerEmail, "TRANSACTION_CREATED", clientIp, auditDetails);

        return saved;
    }

    @Transactional(readOnly = true)
    public List<FinancialTransaction> getUserTransactions(String ownerEmail) {
        return transactionRepository.findByOwnerEmailOrderByCreatedAtDesc(ownerEmail);
    }
}
