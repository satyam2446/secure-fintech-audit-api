package com.satyam.auditapi.dto;

public record AuditVerificationResult(
    boolean chainValid,
    int totalRecordsChecked,
    Long tamperedRecordId,
    String message
) {}
