package com.claimsphere;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.math.BigDecimal;
import java.time.*;
@Configuration
class SeedData {
    @Bean CommandLineRunner seed(UserRepository users, PolicyRepository policies, PasswordEncoder passwords,
                                   @Value("${app.demo-seed}") boolean enabled){
        return args->{
            if(!enabled)return;
            var customer=ensure(users,passwords,"customer@claimsphere.demo","Aarav Mehta",Role.CUSTOMER);
            ensure(users,passwords,"officer@claimsphere.demo","Riya Shah",Role.OFFICER);
            ensure(users,passwords,"admin@claimsphere.demo","Dev Patel",Role.ADMIN);
            if(policies.findByCustomerIdOrderByIdAsc(customer.id).isEmpty()){
                policies.save(new Policy("POL-H-1001",customer.id,InsuranceType.HEALTH,new BigDecimal("500000"),LocalDate.now().minusMonths(6),LocalDate.now().plusMonths(6)));
                policies.save(new Policy("POL-M-1002",customer.id,InsuranceType.MOTOR,new BigDecimal("300000"),LocalDate.now().minusMonths(6),LocalDate.now().plusMonths(6)));
            }
        };
    }
    private UserAccount ensure(UserRepository users,PasswordEncoder passwords,String email,String name,Role role){
        return users.findByEmail(email).orElseGet(()->users.save(new UserAccount(email,name,passwords.encode("Demo@12345"),role)));
    }
}
