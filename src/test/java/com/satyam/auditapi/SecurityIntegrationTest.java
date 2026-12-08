package com.satyam.auditapi;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.satyam.auditapi.dto.LoginRequest;
import com.satyam.auditapi.dto.RegisterRequest;
import com.satyam.auditapi.dto.TransactionRequest;
import com.satyam.auditapi.entity.Role;
import com.satyam.auditapi.entity.UserAccount;
import com.satyam.auditapi.repository.UserAccountRepository;
import com.satyam.auditapi.security.JwtService;
import com.satyam.auditapi.security.RateLimitFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserAccountRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    @Autowired private RateLimitFilter rateLimitFilter;

    @BeforeEach
    void setup() {
        rateLimitFilter.reset();
    }

    @Test
    void endToEndAuthTransactionRbacAndAuditVerification() throws Exception {
        // 1. Register a regular USER
        var registerReq = new RegisterRequest("Satyam Nehe", "user1@fintech.test", "StrongPass#2026");
        var regResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.role").value("USER"))
                .andReturn();

        String userToken = objectMapper.readTree(regResult.getResponse().getContentAsString())
                .get("accessToken").asText();

        // 2. Create an idempotent financial transaction as authenticated USER
        var txReq = new TransactionRequest("ACCT_987654", new BigDecimal("2500.50"), "INR", "Vendor payout", "idem-key-0001");
        mockMvc.perform(post("/api/v1/transactions")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(txReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(2500.50))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 3. RBAC check: regular USER must be denied access to /api/v1/audit/verify
        mockMvc.perform(get("/api/v1/audit/verify")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // 4. AUDITOR can verify the SHA-256 hash-chained audit trail
        if (!userRepository.existsByEmail("auditor@fintech.test")) {
            userRepository.save(new UserAccount("Security Auditor", "auditor@fintech.test",
                    passwordEncoder.encode("AuditPass#2026"), Role.AUDITOR));
        }
        String auditorToken = jwtService.generateToken("auditor@fintech.test", Role.AUDITOR);

        mockMvc.perform(get("/api/v1/audit/verify")
                        .header("Authorization", "Bearer " + auditorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chainValid").value(true));
    }

    @Test
    void loginEndpointEnforcesSlidingWindowRateLimit() throws Exception {
        var badLogin = new LoginRequest("nobody@fintech.test", "WrongPass123");
        String payload = objectMapper.writeValueAsString(badLogin);

        // First 5 requests hit auth layer and return 401
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .header("X-Forwarded-For", "203.0.113.55")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isUnauthorized());
        }

        // 6th request within 60 seconds is blocked with 429 Too Many Requests
        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "203.0.113.55")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }
}
