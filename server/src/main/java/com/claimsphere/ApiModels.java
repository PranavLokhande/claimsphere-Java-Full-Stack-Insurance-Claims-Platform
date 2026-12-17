package com.claimsphere;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
record PolicyView(Long id,String number,Long customerId,InsuranceType type,BigDecimal coverage,LocalDate validFrom,LocalDate validUntil) {
    static PolicyView of(Policy p){return new PolicyView(p.id,p.number,p.customerId,p.type,p.coverage,p.validFrom,p.validUntil);}
}
record ClaimInput(@NotNull Long policyId,@NotNull @DecimalMin("1.00") @Digits(integer=13,fraction=2) BigDecimal amount,@NotNull @PastOrPresent LocalDate incidentDate,@NotBlank @Size(min=10,max=2000) String description){}
record TransitionInput(@NotNull ClaimStatus status,@NotBlank @Size(max=1000) String note){}
record ClaimView(Long id,String reference,Long customerId,Long policyId,BigDecimal amount,LocalDate incidentDate,String description,ClaimStatus status,int riskScore,String reviewNote,Instant submittedAt,Instant updatedAt,long version){
    static ClaimView of(Claim c){return new ClaimView(c.id,c.reference,c.customerId,c.policyId,c.amount,c.incidentDate,c.description,c.status,c.riskScore,c.reviewNote,c.submittedAt,c.updatedAt,c.version);}
}
record DocumentView(Long id,String originalName,String contentType,long bytes,Instant uploadedAt){
    static DocumentView of(ClaimDocument d){return new DocumentView(d.id,d.originalName,d.contentType,d.bytes,d.uploadedAt);}
}
record AuditView(String actor,String action,String details,Instant occurredAt){
    static AuditView of(AuditEntry a){return new AuditView(a.actor,a.action,a.details,a.occurredAt);}
}
record SettlementView(Long claimId,String paymentReference,BigDecimal amount,Instant settledAt){
    static SettlementView of(Settlement s){return new SettlementView(s.claimId,s.paymentReference,s.amount,s.settledAt);}
}
record ClaimDetail(ClaimView claim,List<DocumentView> documents,List<AuditView> audit,SettlementView settlement){}
record Dashboard(long total,long open,long approved,long settled,long rejected,BigDecimal settledAmount,Map<ClaimStatus,Long> statusCounts){}
