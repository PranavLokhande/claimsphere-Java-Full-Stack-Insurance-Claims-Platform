package com.claimsphere;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
@Component
class RiskEngine {
    // Explainable triage heuristic; not a trained model or a fraud determination.
    int score(BigDecimal amount,BigDecimal coverage,LocalDate incidentDate,long priorClaims){
        int score=10;
        if(amount.multiply(BigDecimal.valueOf(100)).compareTo(coverage.multiply(BigDecimal.valueOf(75)))>=0)score+=40;
        else if(amount.multiply(BigDecimal.valueOf(100)).compareTo(coverage.multiply(BigDecimal.valueOf(40)))>=0)score+=20;
        if(ChronoUnit.DAYS.between(incidentDate,LocalDate.now())>30)score+=20;
        if(priorClaims>=2)score+=20;
        return Math.min(100,score);
    }
}
