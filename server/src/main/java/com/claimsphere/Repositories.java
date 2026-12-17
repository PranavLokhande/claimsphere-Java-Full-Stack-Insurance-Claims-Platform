package com.claimsphere;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
import java.math.BigDecimal;

interface UserRepository extends JpaRepository<UserAccount,Long> {
    Optional<UserAccount> findByEmail(String email);
}
interface PolicyRepository extends JpaRepository<Policy,Long> {
    List<Policy> findByCustomerIdOrderByIdAsc(Long customerId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Policy p where p.id = :id") Optional<Policy> lockById(@Param("id") Long id);
}
interface ClaimRepository extends JpaRepository<Claim,Long> {
    List<Claim> findAllByOrderBySubmittedAtDesc();
    List<Claim> findByCustomerIdOrderBySubmittedAtDesc(Long customerId);
    long countByCustomerId(Long customerId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Claim c where c.id = :id") Optional<Claim> lockById(@Param("id") Long id);
    @Query("select sum(c.amount) from Claim c where c.policyId = :policyId and c.status in :statuses")
    BigDecimal sumForPolicy(@Param("policyId") Long policyId,@Param("statuses") Collection<ClaimStatus> statuses);
}
interface DocumentRepository extends JpaRepository<ClaimDocument,Long> {
    List<ClaimDocument> findByClaimIdOrderByUploadedAtDesc(Long claimId);
}
interface AuditRepository extends JpaRepository<AuditEntry,Long> {
    List<AuditEntry> findByClaimIdOrderByOccurredAtAsc(Long claimId);
}
interface SettlementRepository extends JpaRepository<Settlement,Long> {
    Optional<Settlement> findByClaimId(Long claimId);
    Optional<Settlement> findByIdempotencyKey(String idempotencyKey);
}
