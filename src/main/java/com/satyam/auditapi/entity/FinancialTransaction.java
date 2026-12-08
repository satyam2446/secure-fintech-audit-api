package com.satyam.auditapi.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "transactions", indexes = {
    @Index(name = "idx_tx_idempotency", columnList = "idempotencyKey", unique = true),
    @Index(name = "idx_tx_owner", columnList = "ownerEmail")
})
public class FinancialTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String ownerEmail;

    @Column(nullable = false, length = 64)
    private String recipientAccount;

    // BigDecimal avoids floating-point rounding bugs in monetary calculations
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, length = 160)
    private String referenceNote;

    @Column(nullable = false, unique = true, length = 64)
    private String idempotencyKey;

    @Column(nullable = false, length = 20)
    private String status = "COMPLETED";

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public FinancialTransaction() {}

    public FinancialTransaction(String ownerEmail, String recipientAccount, BigDecimal amount,
                                String currency, String referenceNote, String idempotencyKey) {
        this.ownerEmail = ownerEmail;
        this.recipientAccount = recipientAccount;
        this.amount = amount;
        this.currency = currency;
        this.referenceNote = referenceNote;
        this.idempotencyKey = idempotencyKey;
        this.status = "COMPLETED";
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getOwnerEmail() { return ownerEmail; }
    public String getRecipientAccount() { return recipientAccount; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getReferenceNote() { return referenceNote; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
