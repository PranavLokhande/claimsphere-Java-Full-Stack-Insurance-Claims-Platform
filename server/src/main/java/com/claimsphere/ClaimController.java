package com.claimsphere;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import java.io.IOException;
import java.util.List;
@RestController @RequestMapping("/api")
class ClaimController {
    private final ClaimService service;private final DocumentService documents;
    ClaimController(ClaimService service,DocumentService documents){this.service=service;this.documents=documents;}
    @GetMapping("/policies") List<PolicyView> policies(@AuthenticationPrincipal Jwt jwt){return service.policies(jwt);}
    @GetMapping("/claims") List<ClaimView> claims(@AuthenticationPrincipal Jwt jwt){return service.list(jwt);}
    @PostMapping("/claims") @ResponseStatus(HttpStatus.CREATED) ClaimView submit(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody ClaimInput in){return service.submit(jwt,in);}
    @GetMapping("/claims/{id}") ClaimDetail detail(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return service.detail(jwt,id);}
    @PatchMapping("/claims/{id}/status") ClaimView status(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@Valid @RequestBody TransitionInput in){return service.transition(jwt,id,in);}
    @PostMapping("/claims/{id}/settle") SettlementView settle(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@RequestHeader("Idempotency-Key") String key){return service.settle(jwt,id,key);}
    @PostMapping("/claims/{id}/documents") @ResponseStatus(HttpStatus.CREATED) DocumentView upload(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@RequestParam("file") MultipartFile file) throws IOException{return documents.upload(jwt,id,file);}
    @GetMapping("/claims/{id}/documents/{docId}") ResponseEntity<Resource> download(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@PathVariable Long docId){
        var d=documents.download(jwt,id,docId);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(d.name()).build().toString()).header("X-Content-Type-Options","nosniff").contentType(MediaType.parseMediaType(d.type())).body(d.resource());
    }
    @GetMapping("/dashboard") Dashboard dashboard(@AuthenticationPrincipal Jwt jwt){return service.dashboard(jwt);}
}
