package com.satyam.auditapi.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "security_audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Instant timestamp;

    @Column(nullable = false, length = 150, updatable = false)
    private String actorEmail;

    @Column(nullable = false, length = 60, updatable = false)
    private String action;

    @Column(nullable = false, length = 45, updatable = false)
    private String clientIp;

    @Column(nullable = false, length = 300, updatable = false)
    private String details;

    @Column(nullable = false, length = 64, updatable = false)
    private String previousHash;

    @Column(nullable = false, length = 64, updatable = false)
    private String entryHash;

    public AuditLog() {}

    public AuditLog(Instant timestamp, String actorEmail, String action, String clientIp,
                    String details, String previousHash, String entryHash) {
        this.timestamp = timestamp;
        this.actorEmail = actorEmail;
        this.action = action;
        this.clientIp = clientIp;
        this.details = details;
        this.previousHash = previousHash;
        this.entryHash = entryHash;
    }

    public Long getId() { return id; }
    public Instant getTimestamp() { return timestamp; }
    public String getActorEmail() { return actorEmail; }
    public String getAction() { return action; }
    public String getClientIp() { return clientIp; }
    public String getDetails() { return details; }
    public String getPreviousHash() { return previousHash; }
    public String getEntryHash() { return entryHash; }
}
