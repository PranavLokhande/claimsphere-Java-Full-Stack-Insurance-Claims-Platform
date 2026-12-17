package com.claimsphere;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
class RiskEngineTest {
    @Test void lowRisk(){assertEquals(10,new RiskEngine().score(new BigDecimal("10000"),new BigDecimal("100000"),LocalDate.now(),0));}
    @Test void highRisk(){assertEquals(90,new RiskEngine().score(new BigDecimal("90000"),new BigDecimal("100000"),LocalDate.now().minusDays(40),2));}
}
