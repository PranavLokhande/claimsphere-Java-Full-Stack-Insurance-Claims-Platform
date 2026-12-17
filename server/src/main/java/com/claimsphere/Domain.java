package com.claimsphere;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

enum Role { CUSTOMER, OFFICER, ADMIN }
enum ClaimStatus { SUBMITTED, UNDER_REVIEW, APPROVED, REJECTED, SETTLED }
enum InsuranceType { HEALTH, MOTOR, HOME, TRAVEL }

@Entity @Table(name="app_users")
class UserAccount {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Column(nullable=false,unique=true) String email;
    @Column(nullable=false) String name;
    @Column(nullable=false) String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable=false) Role role;
    protected UserAccount() {}
    UserAccount(String email,String name,String passwordHash,Role role) {
        this.email=email;this.name=name;this.passwordHash=passwordHash;this.role=role;
    }
}
@Entity @Table(name="policies")
class Policy {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Column(unique=true,nullable=false) String number;
    @Column(nullable=false) Long customerId;
    @Enumerated(EnumType.STRING) @Column(nullable=false) InsuranceType type;
    @Column(nullable=false,precision=15,scale=2) BigDecimal coverage;
    @Column(nullable=false) LocalDate validFrom;
    @Column(nullable=false) LocalDate validUntil;
    @Version long version;
    protected Policy() {}
    Policy(String number,Long customerId,InsuranceType type,BigDecimal coverage,LocalDate from,LocalDate until) {
        this.number=number;this.customerId=customerId;this.type=type;this.coverage=coverage;this.validFrom=from;this.validUntil=until;
    }
}
@Entity @Table(name="claims")
class Claim {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Column(nullable=false,unique=true) String reference;
    @Column(nullable=false) Long customerId;
    @Column(nullable=false) Long policyId;
    @Column(nullable=false,precision=15,scale=2) BigDecimal amount;
    @Column(nullable=false) LocalDate incidentDate;
    @Column(nullable=false,length=2000) String description;
    @Enumerated(EnumType.STRING) @Column(nullable=false) ClaimStatus status;
    @Column(nullable=false) int riskScore;
    @Column(length=1000) String reviewNote;
    @Column(nullable=false) Instant submittedAt;
    @Column(nullable=false) Instant updatedAt;
    @Version long version;
    protected Claim() {}
}
@Entity @Table(name="claim_documents")
class ClaimDocument {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Column(nullable=false) Long claimId;
    @Column(nullable=false) String originalName;
    @Column(nullable=false,unique=true) String storageKey;
    @Column(nullable=false) String contentType;
    @Column(nullable=false) long bytes;
    @Column(nullable=false) Instant uploadedAt;
    protected ClaimDocument() {}
}
@Entity @Table(name="claim_audit")
class AuditEntry {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Column(nullable=false) Long claimId;
    @Column(nullable=false) String actor;
    @Column(nullable=false) String action;
    @Column(length=1500) String details;
    @Column(nullable=false) Instant occurredAt;
    protected AuditEntry() {}
    AuditEntry(Long claimId,String actor,String action,String details) {
        this.claimId=claimId;this.actor=actor;this.action=action;this.details=details;this.occurredAt=Instant.now();
    }
}
@Entity @Table(name="settlements")
class Settlement {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Column(nullable=false,unique=true) Long claimId;
    @Column(nullable=false,unique=true) String idempotencyKey;
    @Column(nullable=false,unique=true) String paymentReference;
    @Column(nullable=false,precision=15,scale=2) BigDecimal amount;
    @Column(nullable=false) Instant settledAt;
    protected Settlement() {}
}
