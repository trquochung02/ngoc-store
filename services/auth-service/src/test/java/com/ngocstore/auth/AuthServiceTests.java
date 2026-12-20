package com.ngocstore.auth;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String login(String u, String p) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + u + "\",\"password\":\"" + p + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void authSecurity_profile_internalLookup_andInstantLockout() throws Exception {
        // 1. Block ADMIN self-registration
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"bad_admin\",\"password\":\"123456\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());

        // 2. Public salers list
        mockMvc.perform(get("/api/products/salers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // 3. Internal user lookup requires X-Internal-Secret
        mockMvc.perform(get("/internal/users/2"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/internal/users/2").header("X-Internal-Secret", "TEST_INTERNAL_SECRET"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bankAccountNo").value("0988776655"));

        // 4. Buyer profile & password change
        String buyerToken = login("buyer1", "123456");
        mockMvc.perform(put("/api/auth/profile")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Minh Thu Updated\",\"phone\":\"0911223344\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Minh Thu Updated"));

        // 5. Admin locks buyer1 -> buyer1 JWT rejected immediately on /api/auth/me (401)
        String adminToken = login("admin", "123456");
        mockMvc.perform(put("/api/admin/users/4/toggle-status")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isUnauthorized());

        // Restore active
        mockMvc.perform(put("/api/admin/users/4/toggle-status")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
    }
}
