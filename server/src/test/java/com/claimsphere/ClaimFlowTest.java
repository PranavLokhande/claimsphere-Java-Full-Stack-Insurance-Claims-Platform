package com.claimsphere;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import java.time.LocalDate;
import java.util.Map;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:testclaims;MODE=PostgreSQL;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop","app.upload-directory=target/test-uploads","app.demo-seed=true"})
@AutoConfigureMockMvc
class ClaimFlowTest {
    @Autowired MockMvc mvc;@Autowired ObjectMapper json;
    private String login(String role) throws Exception {
        var result=mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("email",role+"@claimsphere.demo","password","Demo@12345")))).andExpect(status().isOk()).andReturn();
        return "Bearer "+json.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }
    @Test void fullClaimWorkflowAndAuthorization() throws Exception {
        String customer=login("customer"),officer=login("officer"),admin=login("admin");
        mvc.perform(get("/api/claims")).andExpect(status().isUnauthorized());
        var policies=mvc.perform(get("/api/policies").header("Authorization",customer)).andExpect(status().isOk()).andReturn();
        long policyId=json.readTree(policies.getResponse().getContentAsString()).get(0).get("id").asLong();
        String body=json.writeValueAsString(Map.of("policyId",policyId,"amount",15000,"incidentDate",LocalDate.now().toString(),"description","Emergency hospital costs covered by this policy"));
        var created=mvc.perform(post("/api/claims").header("Authorization",customer).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("SUBMITTED")).andReturn();
        long id=json.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        var review="{\"status\":\"UNDER_REVIEW\",\"note\":\"Review started\"}";
        var approve="{\"status\":\"APPROVED\",\"note\":\"Evidence checked\"}";
        mvc.perform(patch("/api/claims/{id}/status",id).header("Authorization",customer).contentType(MediaType.APPLICATION_JSON).content(review)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/claims/{id}/status",id).header("Authorization",officer).contentType(MediaType.APPLICATION_JSON).content(review)).andExpect(status().isOk());
        mvc.perform(patch("/api/claims/{id}/status",id).header("Authorization",officer).contentType(MediaType.APPLICATION_JSON).content(approve)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/claims/{id}/status",id).header("Authorization",admin).contentType(MediaType.APPLICATION_JSON).content(approve)).andExpect(status().isConflict());
        var file=new MockMultipartFile("file","invoice.pdf","application/pdf","%PDF-1.4 demo".getBytes());
        mvc.perform(multipart("/api/claims/{id}/documents",id).file(file).header("Authorization",customer)).andExpect(status().isCreated());
        mvc.perform(patch("/api/claims/{id}/status",id).header("Authorization",admin).contentType(MediaType.APPLICATION_JSON).content(approve)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
        String key="test-settlement-123";
        var first=mvc.perform(post("/api/claims/{id}/settle",id).header("Authorization",admin).header("Idempotency-Key",key)).andExpect(status().isOk()).andReturn();
        var second=mvc.perform(post("/api/claims/{id}/settle",id).header("Authorization",admin).header("Idempotency-Key",key)).andExpect(status().isOk()).andReturn();
        org.junit.jupiter.api.Assertions.assertEquals(json.readTree(first.getResponse().getContentAsString()).get("paymentReference"),json.readTree(second.getResponse().getContentAsString()).get("paymentReference"));
        mvc.perform(get("/api/claims/{id}",id).header("Authorization",customer)).andExpect(status().isOk()).andExpect(jsonPath("$.claim.status").value("SETTLED")).andExpect(jsonPath("$.audit.length()").value(5));
    }
    @Test void invalidLoginRejected() throws Exception{
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"customer@claimsphere.demo\",\"password\":\"bad\"}")).andExpect(status().isUnauthorized());
    }
}
