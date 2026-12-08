package com.satyam.auditapi.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record TransactionRequest(
    @NotBlank(message = "Recipient account is required")
    @Pattern(regexp = "^[A-Za-z0-9_-]{6,32}$", message = "Invalid recipient account identifier")
    String recipientAccount,

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    @DecimalMax(value = "1000000.00", message = "Amount exceeds single transaction limit")
    BigDecimal amount,

    @NotBlank
    @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a 3-letter ISO code (e.g., INR, USD)")
    String currency,

    @NotBlank
    @Size(max = 140, message = "Reference note cannot exceed 140 characters")
    String referenceNote,

    @NotBlank(message = "Idempotency key is required to prevent duplicate transactions")
    @Size(min = 8, max = 64)
    String idempotencyKey
) {}
