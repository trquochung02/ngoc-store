package com.ngocstore.catalog;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Date;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    private String mintToken(String username, String role, long userId) {
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .claim("userId", userId)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600_000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret)), Jwts.SIG.HS256)
                .compact();
    }

    @Test
    void catalogSearch_ownership_andInternalStockReservationAndRestoration() throws Exception {
        // 1. Public health & seeded bangle filters
        mockMvc.perform(get("/api/products/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("catalog-service"))
                .andExpect(jsonPath("$.products", greaterThanOrEqualTo(6)));

        mockMvc.perform(get("/api/products").param("bangleType", "CHOT_VONG").param("sort", "price_asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // 2. Internal stock reserve WITHOUT secret -> 403
        mockMvc.perform(post("/internal/stock/reserve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":3,\"quantity\":1}]}"))
                .andExpect(status().isForbidden());

        // 3. Reserve unique product #3 (stock=1 -> becomes 0 / SOLD_OUT)
        mockMvc.perform(post("/internal/stock/reserve")
                        .header("X-Internal-Secret", "TEST_INTERNAL_SECRET")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":3,\"quantity\":1}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productId").value(3))
                .andExpect(jsonPath("$[0].salerId").value(3));

        // 4. Second reservation on product #3 must fail (out of stock!)
        mockMvc.perform(post("/internal/stock/reserve")
                        .header("X-Internal-Secret", "TEST_INTERNAL_SECRET")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":3,\"quantity\":1}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("chỉ còn 0")));

        // 5. Restore stock on product #3 -> becomes ACTIVE stock=1 again
        mockMvc.perform(post("/internal/stock/restore")
                        .header("X-Internal-Secret", "TEST_INTERNAL_SECRET")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":3,\"quantity\":1}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESTORED"));

        mockMvc.perform(get("/api/products/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(1))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // 6. Saler ownership check: Saler 2 (ID=3) cannot edit Saler 1's product #1
        String saler2Jwt = mintToken("saler2", "SALER", 3L);
        mockMvc.perform(put("/api/saler/products/1")
                        .header("Authorization", "Bearer " + saler2Jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hijack Attempt\"}"))
                .andExpect(status().isForbidden());
    }
}
