package com.claimsphere;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.oauth2.jwt.Jwt;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;

@Service
class ClaimService {
    final UserRepository users;final PolicyRepository policies;final ClaimRepository claims;final DocumentRepository docs;final AuditRepository audits;final SettlementRepository settlements;final RiskEngine risk;
    ClaimService(UserRepository users,PolicyRepository policies,ClaimRepository claims,DocumentRepository docs,AuditRepository audits,SettlementRepository settlements,RiskEngine risk){
        this.users=users;this.policies=policies;this.claims=claims;this.docs=docs;this.audits=audits;this.settlements=settlements;this.risk=risk;
    }
    UserAccount actor(Jwt jwt){return users.findByEmail(jwt.getSubject()).orElseThrow(()->error(HttpStatus.UNAUTHORIZED,"Account unavailable"));}
    private boolean customer(UserAccount a){return a.role==Role.CUSTOMER;}
    private void staff(UserAccount a){if(customer(a))throw error(HttpStatus.FORBIDDEN,"Staff access required");}
    Claim accessible(Long id,UserAccount actor){
        Claim c=claims.findById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Claim not found"));
        if(customer(actor)&&!c.customerId.equals(actor.id))throw error(HttpStatus.NOT_FOUND,"Claim not found");
        return c;
    }
    @Transactional(readOnly=true) List<PolicyView> policies(Jwt jwt){
        var a=actor(jwt);
        return (customer(a)?policies.findByCustomerIdOrderByIdAsc(a.id):policies.findAll()).stream().map(PolicyView::of).toList();
    }
    @Transactional(readOnly=true) List<ClaimView> list(Jwt jwt){return scoped(actor(jwt)).stream().map(ClaimView::of).toList();}
    private List<Claim> scoped(UserAccount a){return customer(a)?claims.findByCustomerIdOrderBySubmittedAtDesc(a.id):claims.findAllByOrderBySubmittedAtDesc();}
    @Transactional ClaimView submit(Jwt jwt,ClaimInput in){
        var a=actor(jwt);
        if(!customer(a))throw error(HttpStatus.FORBIDDEN,"Only customers submit claims");
        var p=policies.lockById(in.policyId()).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Policy not found"));
        if(!a.id.equals(p.customerId))throw error(HttpStatus.NOT_FOUND,"Policy not found");
        if(in.incidentDate().isBefore(p.validFrom)||in.incidentDate().isAfter(p.validUntil))throw error(HttpStatus.BAD_REQUEST,"Incident must fall within policy coverage dates");
        if(in.amount().compareTo(p.coverage)>0)throw error(HttpStatus.BAD_REQUEST,"Amount exceeds policy coverage");
        var c=new Claim();c.reference="CLM-"+UUID.randomUUID().toString().substring(0,12).toUpperCase(Locale.ROOT);
        c.customerId=a.id;c.policyId=p.id;c.amount=in.amount();c.incidentDate=in.incidentDate();c.description=in.description().trim();
        c.status=ClaimStatus.SUBMITTED;c.riskScore=risk.score(in.amount(),p.coverage,in.incidentDate(),claims.countByCustomerId(a.id));c.submittedAt=Instant.now();c.updatedAt=c.submittedAt;
        c=claims.save(c);log(c,a,"SUBMITTED","Claim received");
        return ClaimView.of(c);
    }
    @Transactional(readOnly=true) ClaimDetail detail(Jwt jwt,Long id){
        var c=accessible(id,actor(jwt));
        return new ClaimDetail(ClaimView.of(c),docs.findByClaimIdOrderByUploadedAtDesc(id).stream().map(DocumentView::of).toList(),audits.findByClaimIdOrderByOccurredAtAsc(id).stream().map(AuditView::of).toList(),settlements.findByClaimId(id).map(SettlementView::of).orElse(null));
    }
    @Transactional ClaimView transition(Jwt jwt,Long id,TransitionInput in){
        var a=actor(jwt);staff(a);
        var c=claims.lockById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Claim not found"));
        var target=in.status();
        boolean allowed=(c.status==ClaimStatus.SUBMITTED&&target==ClaimStatus.UNDER_REVIEW)||(c.status==ClaimStatus.UNDER_REVIEW&&(target==ClaimStatus.APPROVED||target==ClaimStatus.REJECTED));
        if(!allowed)throw error(HttpStatus.CONFLICT,"Invalid claim status transition");
        if(target==ClaimStatus.APPROVED){
            if(a.role!=Role.ADMIN)throw error(HttpStatus.FORBIDDEN,"Admin approval required");
            if(docs.findByClaimIdOrderByUploadedAtDesc(id).isEmpty())throw error(HttpStatus.CONFLICT,"At least one supporting document required");
            var p=policies.lockById(c.policyId).orElseThrow();
            var reserved=claims.sumForPolicy(p.id,List.of(ClaimStatus.APPROVED,ClaimStatus.SETTLED));
            if(reserved==null)reserved=BigDecimal.ZERO;
            if(reserved.add(c.amount).compareTo(p.coverage)>0)throw error(HttpStatus.CONFLICT,"Remaining policy coverage is insufficient");
        }
        c.status=target;c.reviewNote=in.note();c.updatedAt=Instant.now();log(c,a,target.name(),in.note());
        return ClaimView.of(claims.save(c));
    }
    @Transactional SettlementView settle(Jwt jwt,Long id,String key){
        var a=actor(jwt);if(a.role!=Role.ADMIN)throw error(HttpStatus.FORBIDDEN,"Admin settlement required");
        if(key==null||!key.matches("[A-Za-z0-9_-]{8,100}"))throw error(HttpStatus.BAD_REQUEST,"Valid Idempotency-Key header required");
        var c=claims.lockById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Claim not found"));
        var existing=settlements.findByIdempotencyKey(key);
        if(existing.isPresent()){
            if(!existing.get().claimId.equals(id))throw error(HttpStatus.CONFLICT,"Key already used for a different claim");
            return SettlementView.of(existing.get());
        }
        if(c.status!=ClaimStatus.APPROVED)throw error(HttpStatus.CONFLICT,"Only approved claims can settle");
        var s=new Settlement();s.claimId=c.id;s.amount=c.amount;s.idempotencyKey=key;s.paymentReference="SIM-"+UUID.randomUUID();s.settledAt=Instant.now();
        settlements.save(s);c.status=ClaimStatus.SETTLED;c.updatedAt=s.settledAt;log(c,a,"SETTLED","Simulated payment: "+s.paymentReference);
        return SettlementView.of(s);
    }
    @Transactional(readOnly=true) Dashboard dashboard(Jwt jwt){
        var list=scoped(actor(jwt));var counts=new EnumMap<ClaimStatus,Long>(ClaimStatus.class);
        for(var status:ClaimStatus.values())counts.put(status,list.stream().filter(c->c.status==status).count());
        var total=list.stream().filter(c->c.status==ClaimStatus.SETTLED).map(c->c.amount).reduce(BigDecimal.ZERO,BigDecimal::add);
        return new Dashboard(list.size(),counts.get(ClaimStatus.SUBMITTED)+counts.get(ClaimStatus.UNDER_REVIEW),counts.get(ClaimStatus.APPROVED),counts.get(ClaimStatus.SETTLED),counts.get(ClaimStatus.REJECTED),total,counts);
    }
    void log(Claim c,UserAccount a,String action,String details){audits.save(new AuditEntry(c.id,a.email,action,details));}
    static ResponseStatusException error(HttpStatus code,String message){return new ResponseStatusException(code,message);}
}
