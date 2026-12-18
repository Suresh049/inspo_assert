package com.stanbic.botswana.assetmonitor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.simulator.enabled=false")
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class AuthAndTenantIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void protectedEndpointRejectsUnauthenticatedRequests() throws Exception {
        System.out.println("[Test] 1. protectedEndpointRejectsUnauthenticatedRequests");
        mockMvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isUnauthorized());
        System.out.println("[Test] 1. DONE");
    }

    @Test
    void stanbicLoginAndTenantScopedEndpointsWork() throws Exception {
        System.out.println("[Test] 2. stanbicLoginAndTenantScopedEndpointsWork");
        String loginBody = """
                {
                  "email": "admin@stanbic.co.bw",
                  "password": "Stanbic@2026",
                  "rememberMe": false
                }
                """;

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                .andExpect(jsonPath("$.user.orgId").value("ORG-STANBIC-BW"))
                .andExpect(jsonPath("$.user.role").value("SYSTEM_ADMIN"))
                .andExpect(jsonPath("$.tenant.orgId").value("ORG-STANBIC-BW"))
                .andExpect(jsonPath("$.tenant.orgName").value("Stanbic Bank Botswana"))
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String jwt = loginJson.get("token").asText();

        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAssets").value(8))
                .andExpect(jsonPath("$.totalReaders").value(8))
                .andExpect(jsonPath("$.openAlerts").value(2));

        mockMvc.perform(get("/api/tenant/organization")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orgId").value("ORG-STANBIC-BW"))
                .andExpect(jsonPath("$.plan").value("ENTERPRISE"));

        mockMvc.perform(get("/api/security/users")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[*].email", hasItems(
                        "admin@stanbic.co.bw",
                        "secops@stanbic.co.bw",
                        "audit@stanbic.co.bw",
                        "facilities@stanbic.co.bw"
                )));

        mockMvc.perform(get("/api/security/retention")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.telemetryDays").value(90))
                .andExpect(jsonPath("$.auditDays").value(2555));
    }

    @Test
    void registrationCreatesIsolatedTenantWithStarterZonesAndRules() throws Exception {
        System.out.println("[Test] 3. registrationCreatesIsolatedTenantWithStarterZonesAndRules");
        String registerBody = """
                {
                  "orgName": "Kalahari Mining Corp",
                  "fullName": "Naledi Khama",
                  "email": "naledi@kalaharimining.co.bw",
                  "password": "Password@2026",
                  "planId": "TRIAL"
                }
                """;

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                .andExpect(jsonPath("$.user.role").value("SYSTEM_ADMIN"))
                .andExpect(jsonPath("$.tenant.orgName").value("Kalahari Mining Corp"))
                .andExpect(jsonPath("$.tenant.plan").value("TRIAL"))
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String newJwt = regJson.get("token").asText();
        String newOrgId = regJson.get("tenant").get("orgId").asText();
        assertNotEquals("ORG-STANBIC-BW", newOrgId);

        // New tenant has zero Stanbic assets/alerts/readers
        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + newJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAssets").value(0))
                .andExpect(jsonPath("$.totalReaders").value(0))
                .andExpect(jsonPath("$.openAlerts").value(0));

        // Viewing zones & alert-rules seeds minimal starter zones and rules for the new tenant
        mockMvc.perform(get("/api/zones")
                        .header("Authorization", "Bearer " + newJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].orgId").value(newOrgId));

        mockMvc.perform(get("/api/alert-rules")
                        .header("Authorization", "Bearer " + newJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].orgId").value(newOrgId));

        mockMvc.perform(get("/api/security/users")
                        .header("Authorization", "Bearer " + newJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].email").value("naledi@kalaharimining.co.bw"));
    }

    @Test
    void securityHeadersRateLimitsPasswordPolicyAndTemplatesWork() throws Exception {
        mockMvc.perform(get("/api/auth/password-policy"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().exists("X-RateLimit-Limit"))
                .andExpect(header().exists("X-RateLimit-Remaining"))
                .andExpect(jsonPath("$.minLength").value(8))
                .andExpect(jsonPath("$.requireSpecialChars").value(true));

        String weakRegister = """
                {
                  "orgName": "Weak Pass Co",
                  "fullName": "Test User",
                  "email": "weak@test.co.bw",
                  "password": "password",
                  "planId": "TRIAL"
                }
                """;
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(weakRegister))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refreshTokenRotationAndLogoutBlacklistWork() throws Exception {
        String loginBody = """
                {
                  "email": "admin@stanbic.co.bw",
                  "password": "Stanbic@2026",
                  "rememberMe": false
                }
                """;

        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .header("X-Client-Platform", "WEB")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                .andExpect(jsonPath("$.refreshToken", not(emptyOrNullString())))
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginRes.getResponse().getContentAsString());
        String accessToken = loginJson.get("token").asText();
        String refreshToken = loginJson.get("refreshToken").asText();

        // Admin can view seeded HTML email templates and login history
        mockMvc.perform(get("/api/security/email-templates")
                        .header("Authorization", "Bearer " + accessToken)
                        .header("X-Client-Platform", "WEB"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].templateName", hasItems(
                        "welcome-and-verification-email",
                        "password-reset-email",
                        "mfa-otp-email"
                )));

        mockMvc.perform(get("/api/security/login-history")
                        .header("Authorization", "Bearer " + accessToken)
                        .header("X-Client-Platform", "WEB"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventType").value("LOGIN_SUCCESS"));

        // Refresh token rotates and issues new tokens
        MvcResult refreshRes = mockMvc.perform(post("/api/auth/token/refresh")
                        .header("X-Client-Platform", "WEB")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                .andExpect(jsonPath("$.refreshToken", not(emptyOrNullString())))
                .andReturn();

        String newAccessToken = objectMapper.readTree(refreshRes.getResponse().getContentAsString())
                .get("token").asText();

        // Old refresh token cannot be reused after rotation
        mockMvc.perform(post("/api/auth/token/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isUnauthorized());

        // Logout blacklists the active access token
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + newAccessToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + newAccessToken))
                .andExpect(status().isUnauthorized());
    }
}
