package com.ngocstore.order;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ngocstore.order.dto.OrderDtos;
import com.ngocstore.order.service.OrderServiceClients;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private OrderServiceClients clients;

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
    void multiSalerCheckout_sagaRollback_reconcileAndOwnership() throws Exception {
        // 1. Invalid phone rejected
        mockMvc.perform(post("/api/orders/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"A\",\"customerPhone\":\"123\",\"customerAddress\":\"HN\",\"items\":[{\"productId\":1,\"quantity\":1}]}"))
                .andExpect(status().isBadRequest());

        // 2. Saga compensation test: if Saler has no bank account, restoreStock MUST be called!
        when(clients.reserveStock(anyList())).thenReturn(List.of(
                OrderDtos.ReservedItemSnapshot.builder()
                        .productId(9L).productName("Vòng Test").quantity(1).price(new BigDecimal("10000000"))
                        .salerId(99L).build()));
        when(clients.fetchSaler(99L)).thenReturn(
                OrderDtos.SalerSnapshot.builder().id(99L).shopName("Shop Chưa STK").bankAccountNo("").build());

        mockMvc.perform(post("/api/orders/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"Khách\",\"customerPhone\":\"0988111222\",\"customerAddress\":\"HN\",\"items\":[{\"productId\":9,\"quantity\":1}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("chưa cấu hình tài khoản ngân hàng")));
        verify(clients, times(1)).restoreStock(anyList());

        // 3. Multi-Saler split checkout (Saler 2 & Saler 3)
        reset(clients);
        when(clients.reserveStock(anyList())).thenReturn(List.of(
                OrderDtos.ReservedItemSnapshot.builder()
                        .productId(1L).productName("Bản Hẹ").bangleType("BAN_HE").wristSize("54mm")
                        .quantity(1).price(new BigDecimal("28500000")).salerId(2L).build(),
                OrderDtos.ReservedItemSnapshot.builder()
                        .productId(3L).productName("Quý Phi").bangleType("BAN_QUY_PHI").wristSize("53x48mm")
                        .quantity(1).price(new BigDecimal("35000000")).salerId(3L).build()
        ));
        when(clients.fetchSaler(2L)).thenReturn(OrderDtos.SalerSnapshot.builder()
                .id(2L).fullName("Trần Quý Bảo").shopName("Ngọc Quý Bảo Các")
                .bankName("MBBank").bankCode("MB").bankAccountNo("0988776655").bankAccountName("TRAN QUY BAO").build());
        when(clients.fetchSaler(3L)).thenReturn(OrderDtos.SalerSnapshot.builder()
                .id(3L).fullName("Lê Hoàng Gia").shopName("Hoàng Gia")
                .bankName("VCB").bankCode("VCB").bankAccountNo("001100456789").bankAccountName("LE HOANG GIA").build());
        when(clients.generateVietQrUrl(any(), any(), any(), any(), any())).thenReturn("https://img.vietqr.io/demo.png");

        MvcResult checkoutRes = mockMvc.perform(post("/api/orders/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"Minh Thư\",\"customerPhone\":\"0909555666\",\"customerAddress\":\"123 Lê Lợi, Q1, TP.HCM\",\"items\":[{\"productId\":1,\"quantity\":1},{\"productId\":3,\"quantity\":1}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.splitBySaler").value(true))
                .andExpect(jsonPath("$.orderCount").value(2))
                .andReturn();

        JsonNode order1 = objectMapper.readTree(checkoutRes.getResponse().getContentAsString()).get("orders").get(0);
        String code1 = order1.get("orderCode").asText();
        long id1 = order1.get("id").asLong();

        // 4. Guest phone lookup masks address
        mockMvc.perform(get("/api/orders/track").param("phone", "0909555666"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].addressMasked").value(true));

        // 5. Internal reconcile: ACCOUNT_MISMATCH -> PARTIAL -> PAID
        mockMvc.perform(post("/internal/orders/reconcile")
                        .header("X-Internal-Secret", "TEST_INTERNAL_SECRET")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderCode\":\"" + code1 + "\",\"amount\":28500000,\"receivedAccount\":\"999999\",\"referenceNumber\":\"R1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("ACCOUNT_MISMATCH"));

        mockMvc.perform(post("/internal/orders/reconcile")
                        .header("X-Internal-Secret", "TEST_INTERNAL_SECRET")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderCode\":\"" + code1 + "\",\"amount\":10000000,\"receivedAccount\":\"0988776655\",\"referenceNumber\":\"R2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("PARTIAL"))
                .andExpect(jsonPath("$.remainingAmount").value(18500000));

        mockMvc.perform(post("/internal/orders/reconcile")
                        .header("X-Internal-Secret", "TEST_INTERNAL_SECRET")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderCode\":\"" + code1 + "\",\"amount\":18500000,\"receivedAccount\":\"0988776655\",\"referenceNumber\":\"R3\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("MATCHED"));

        mockMvc.perform(get("/api/orders/status/" + code1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.shippingStatus").value("CONFIRMED"));

        // 6. Saler ownership check
        String saler2Jwt = mintToken("saler2", "SALER", 3L);
        String saler1Jwt = mintToken("saler1", "SALER", 2L);

        mockMvc.perform(put("/api/saler/orders/" + id1 + "/shipping")
                        .header("Authorization", "Bearer " + saler2Jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHIPPING\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/saler/orders/" + id1 + "/shipping")
                        .header("Authorization", "Bearer " + saler1Jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHIPPING\",\"shippingCarrier\":\"Viettel Post\",\"trackingNumber\":\"VTP777\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingNumber").value("VTP777"));
    }
}
