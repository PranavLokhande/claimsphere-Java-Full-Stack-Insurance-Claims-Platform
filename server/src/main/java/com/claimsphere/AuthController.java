package com.claimsphere;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;

@RestController @RequestMapping("/api/auth")
class AuthController {
    private final UserRepository users;private final PasswordEncoder passwords;private final JwtEncoder encoder;
    AuthController(UserRepository users,PasswordEncoder passwords,JwtEncoder encoder){this.users=users;this.passwords=passwords;this.encoder=encoder;}
    record Login(@NotBlank @Email String email,@NotBlank @Size(max=100) String password){}
    record Session(String token, Long id,String name,String email,Role role){}
    @PostMapping("/login") Session login(@Valid @RequestBody Login input){
        var user=users.findByEmail(input.email().trim().toLowerCase(Locale.ROOT)).orElse(null);
        if(user==null||!passwords.matches(input.password(),user.passwordHash))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid email or password");
        var now=Instant.now();
        var claims=JwtClaimsSet.builder().issuer("claimsphere").subject(user.email).issuedAt(now).expiresAt(now.plusSeconds(3600)).claim("roles",List.of(user.role.name())).claim("uid",user.id).build();
        var token=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
        return new Session(token,user.id,user.name,user.email,user.role);
    }
}
