package com.satyam.auditapi.service;

import com.satyam.auditapi.dto.AuditVerificationResult;
import com.satyam.auditapi.entity.AuditLog;
import com.satyam.auditapi.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;

/**
 * Append-only cryptographic hash-chained audit trail.
 * Each entry hashes (timestamp | actor | action | clientIp | details | previousHash)
 * with SHA-256 so any post-hoc database modification is immediately detectable.
 */
@Service
public class AuditLogService {

    public static final String GENESIS_HASH = "0".repeat(64);
    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public synchronized AuditLog recordEvent(String actorEmail, String action, String clientIp, String details) {
        Instant timestamp = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String previousHash = auditLogRepository.findTopByOrderByIdDesc()
                .map(AuditLog::getEntryHash)
                .orElse(GENESIS_HASH);

        String entryHash = computeSha256(timestamp, actorEmail, action, clientIp, details, previousHash);
        AuditLog log = new AuditLog(timestamp, actorEmail, action, clientIp, details, previousHash, entryHash);
        return auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getAllLogs() {
        return auditLogRepository.findAllByOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public AuditVerificationResult verifyChainIntegrity() {
        List<AuditLog> logs = auditLogRepository.findAllByOrderByIdAsc();
        String expectedPrevHash = GENESIS_HASH;

        for (AuditLog entry : logs) {
            if (!expectedPrevHash.equals(entry.getPreviousHash())) {
                return new AuditVerificationResult(
                        false, logs.size(), entry.getId(),
                        "Chain link mismatch at audit record ID " + entry.getId()
                );
            }
            String recomputed = computeSha256(
                    entry.getTimestamp(), entry.getActorEmail(), entry.getAction(),
                    entry.getClientIp(), entry.getDetails(), entry.getPreviousHash()
            );
            if (!recomputed.equals(entry.getEntryHash())) {
                return new AuditVerificationResult(
                        false, logs.size(), entry.getId(),
                        "Hash verification failed (tampering detected) at audit record ID " + entry.getId()
                );
            }
            expectedPrevHash = entry.getEntryHash();
        }

        return new AuditVerificationResult(true, logs.size(), null, "All audit log entries passed SHA-256 chain verification.");
    }

    public static String computeSha256(Instant timestamp, String actorEmail, String action,
                                       String clientIp, String details, String previousHash) {
        String payload = String.join("|",
                timestamp.toString(),
                actorEmail,
                action,
                clientIp,
                details,
                previousHash
        );
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }
}
