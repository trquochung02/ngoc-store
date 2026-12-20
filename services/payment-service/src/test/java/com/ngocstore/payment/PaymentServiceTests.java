package com.ngocstore.payment;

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
class PaymentServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    private String mintAdminToken() {
        return Jwts.builder()
                .subject("admin")
                .claim("role", "ADMIN")
                .claim("userId", 1L)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600_000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret)), Jwts.SIG.HS256)
                .compact();
    }

    @Test
    void webhookSecurity_idempotency_ledgerAndVietQrValidation() throws Exception {
        // 1. Health & config public
        mockMvc.perform(get("/api/payment/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("payment-service"));

        // 2. Webhook without API key -> 401
        mockMvc.perform(post("/api/payment/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"CK NGOC123\",\"transferAmount\":100000}"))
                .andExpect(status().isUnauthorized());

        // 3. Unmatched transfer logged to bank_transactions + duplicate blocked idempotently
        mockMvc.perform(post("/api/payment/webhook")
                        .header("Authorization", "Apikey TEST_WEBHOOK_KEY_8083")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gateway\":\"SePay\",\"accountNumber\":\"0988776655\",\"referenceNumber\":\"REF_UNMATCH_1\",\"content\":\"Chuyen khoan khong ghi ma\",\"transferAmount\":500000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("UNMATCHED"));

        mockMvc.perform(post("/api/payment/webhook")
                        .header("Authorization", "Apikey TEST_WEBHOOK_KEY_8083")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gateway\":\"SePay\",\"accountNumber\":\"0988776655\",\"referenceNumber\":\"REF_UNMATCH_1\",\"content\":\"Chuyen khoan khong ghi ma\",\"transferAmount\":500000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("DUPLICATE"));

        // 4. Admin can view bank transaction ledger
        mockMvc.perform(get("/api/admin/transactions")
                        .header("Authorization", "Bearer " + mintAdminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].referenceNumber").value("REF_UNMATCH_1"));

        // 5. Internal VietQR rejects blank STK and generates valid URL with real STK
        mockMvc.perform(post("/internal/payment/vietqr")
                        .header("X-Internal-Secret", "TEST_INTERNAL_SECRET")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bankCode\":\"MB\",\"accountNo\":\"\",\"amount\":1000000,\"orderCode\":\"NGOC999\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/internal/payment/vietqr")
                        .header("X-Internal-Secret", "TEST_INTERNAL_SECRET")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bankCode\":\"MB\",\"accountNo\":\"0988776655\",\"accountName\":\"TRAN QUY BAO\",\"amount\":1000000,\"orderCode\":\"NGOC999\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.qrUrl", containsString("img.vietqr.io/image/MB-0988776655")));
    }
}
