package com.ngocstore;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NgocStoreIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void security_blocksAdminSelfRegistration() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"hacker_admin\",\"password\":\"123456\",\"fullName\":\"Hacker\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("ADMIN")));
    }

    @Test
    void security_blocksAnonymousUploadAndBadFileExtensions() throws Exception {
        MockMultipartFile htmlFile = new MockMultipartFile("file", "xss.html", "text/html", "<script>alert(1)</script>".getBytes());

        // Anonymous upload blocked (403)
        mockMvc.perform(multipart("/api/files/upload").file(htmlFile))
                .andExpect(status().isForbidden());

        // Authenticated Saler uploading .html blocked (400)
        String salerToken = loginAndGetToken("saler1", "123456");
        mockMvc.perform(multipart("/api/files/upload")
                        .file(htmlFile)
                        .header("Authorization", "Bearer " + salerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("không được hỗ trợ")));

        // Valid image & video accepted
        MockMultipartFile jpgFile = new MockMultipartFile("file", "jade.jpg", "image/jpeg", new byte[]{1, 2, 3});
        mockMvc.perform(multipart("/api/files/upload")
                        .file(jpgFile)
                        .header("Authorization", "Bearer " + salerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mediaType").value("IMAGE"));

        MockMultipartFile mp4File = new MockMultipartFile("file", "soi_ngoc.mp4", "video/mp4", new byte[]{1, 2, 3});
        mockMvc.perform(multipart("/api/files/upload")
                        .file(mp4File)
                        .header("Authorization", "Bearer " + salerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mediaType").value("VIDEO"));
    }

    @Test
    void catalog_combinedFilterWorksWithStandardizedBangleCodes() throws Exception {
        // Filter by BAN_HE
        mockMvc.perform(get("/api/products").param("bangleType", "BAN_HE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].bangleType").value("BAN_HE"));

        // Filter by CHOT_VONG + price range + sort
        mockMvc.perform(get("/api/products")
                        .param("bangleType", "CHOT_VONG")
                        .param("maxPrice", "20000000")
                        .param("sort", "price_asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // Public salers list
        mockMvc.perform(get("/api/products/salers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));
    }

    @Test
    void multiSalerCheckout_reconciliationWebhook_ownershipAndAdminAuditLog() throws Exception {
        // Product 1 belongs to saler1 (MBBank 0988776655, stock=2)
        // Product 3 belongs to saler2 (VCB 001100456789, stock=1 - unique jade bangle!)
        MvcResult checkoutRes = mockMvc.perform(post("/api/orders/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" +
                                "\"customerName\":\"Khách Vãng Lai\"," +
                                "\"customerPhone\":\"0909111222\"," +
                                "\"customerAddress\":\"123 Nguyễn Huệ, Quận 1, TP. HCM\"," +
                                "\"items\":[{\"productId\":1,\"quantity\":1},{\"productId\":3,\"quantity\":1}]" +
                                "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.splitBySaler").value(true))
                .andExpect(jsonPath("$.orderCount").value(2))
                .andReturn();

        JsonNode checkoutJson = objectMapper.readTree(checkoutRes.getResponse().getContentAsString());
        JsonNode order1 = checkoutJson.get("orders").get(0); // Saler 1
        JsonNode order2 = checkoutJson.get("orders").get(1); // Saler 2

        String orderCode1 = order1.get("orderCode").asText();
        long orderId1 = order1.get("id").asLong();
        String saler1Acc = order1.get("bankAccountNo").asText();
        long total1 = order1.get("totalAmount").asLong();

        // Stock reservation test: Product 3 had stock=1, so second buyer trying to buy it immediately must fail!
        mockMvc.perform(post("/api/orders/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" +
                                "\"customerName\":\"Khách Thứ Hai\"," +
                                "\"customerPhone\":\"0909333444\"," +
                                "\"customerAddress\":\"Hà Nội\"," +
                                "\"items\":[{\"productId\":3,\"quantity\":1}]" +
                                "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("chỉ còn 0")));

        // Privacy mask on unauthenticated guest lookup by phone
        mockMvc.perform(get("/api/orders/track").param("phone", "0909111222"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].addressMasked").value(true))
                .andExpect(jsonPath("$[0].customerAddress", startsWith("***")));

        // 1. Webhook WITHOUT API key must return 401
        mockMvc.perform(post("/api/payment/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + orderCode1 + "\",\"transferAmount\":" + total1 + "}"))
                .andExpect(status().isUnauthorized());

        // 2. Webhook WITH wrong Saler bank account must fail with ACCOUNT_MISMATCH
        mockMvc.perform(post("/api/payment/webhook")
                        .header("Authorization", "Apikey TEST_SECRET_KEY_999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gateway\":\"SePay\",\"accountNumber\":\"9999999999\",\"referenceNumber\":\"REF_WRONG_ACC\",\"content\":\"CK " + orderCode1 + "\",\"transferAmount\":" + total1 + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("ACCOUNT_MISMATCH"));

        // 3. Partial payment (half amount) -> status becomes PARTIAL
        long half = total1 / 2;
        long rest = total1 - half;
        mockMvc.perform(post("/api/payment/webhook")
                        .header("Authorization", "Apikey TEST_SECRET_KEY_999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gateway\":\"SePay\",\"accountNumber\":\"" + saler1Acc + "\",\"referenceNumber\":\"REF_PART1\",\"content\":\"CK " + orderCode1 + "\",\"transferAmount\":" + half + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("PARTIAL"));

        mockMvc.perform(get("/api/orders/status/" + orderCode1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("PARTIAL"))
                .andExpect(jsonPath("$.remainingAmount").value(rest));

        // 4. Duplicate webhook with same referenceNumber -> ignored idempotently!
        mockMvc.perform(post("/api/payment/webhook")
                        .header("Authorization", "Apikey TEST_SECRET_KEY_999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gateway\":\"SePay\",\"accountNumber\":\"" + saler1Acc + "\",\"referenceNumber\":\"REF_PART1\",\"content\":\"CK " + orderCode1 + "\",\"transferAmount\":" + half + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("DUPLICATE"));

        // 5. Remaining balance arrives -> status becomes PAID & shipping auto-CONFIRMED
        mockMvc.perform(post("/api/payment/webhook")
                        .header("Authorization", "Apikey TEST_SECRET_KEY_999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gateway\":\"SePay\",\"accountNumber\":\"" + saler1Acc + "\",\"referenceNumber\":\"REF_PART2\",\"content\":\"CK " + orderCode1 + "\",\"transferAmount\":" + rest + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("MATCHED"));

        mockMvc.perform(get("/api/orders/status/" + orderCode1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.shippingStatus").value("CONFIRMED"));

        // 6. Saler 2 MUST NOT be able to modify Saler 1's order shipping!
        String saler2Token = loginAndGetToken("saler2", "123456");
        mockMvc.perform(put("/api/saler/orders/" + orderId1 + "/shipping")
                        .header("Authorization", "Bearer " + saler2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHIPPING\"}"))
                .andExpect(status().isForbidden());

        // 7. Saler 1 CAN update their own order with tracking number
        String saler1Token = loginAndGetToken("saler1", "123456");
        mockMvc.perform(put("/api/saler/orders/" + orderId1 + "/shipping")
                        .header("Authorization", "Bearer " + saler1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHIPPING\",\"shippingCarrier\":\"Viettel Post\",\"trackingNumber\":\"VTP998877\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingNumber").value("VTP998877"));

        // 8. Admin /api/admin/transactions returns 200 OK cleanly (no Hibernate Lazy proxy 500 error!)
        String adminToken = loginAndGetToken("admin", "123456");
        mockMvc.perform(get("/api/admin/transactions")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))));

        // 9. Soft-delete product that has existing orders succeeds cleanly without FK crash
        mockMvc.perform(delete("/api/saler/products/1")
                        .header("Authorization", "Bearer " + saler1Token))
                .andExpect(status().isOk());
    }

    @Test
    void admin_moderationCategoryCrudAndJwtRevocationOnLock() throws Exception {
        String adminToken = loginAndGetToken("admin", "123456");

        // Create, update, delete a Category
        MvcResult catRes = mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ngọc Thạch Anh Test\",\"description\":\"Mô tả thử nghiệm\"}"))
                .andExpect(status().isOk())
                .andReturn();
        long catId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/categories/" + catId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ngọc Thạch Anh Updated\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ngọc Thạch Anh Updated"));

        mockMvc.perform(delete("/api/categories/" + catId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Admin hides product 2, then restores ACTIVE
        mockMvc.perform(put("/api/admin/products/2/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"HIDDEN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HIDDEN"));

        mockMvc.perform(put("/api/admin/products/2/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Lock buyer1 -> existing JWT is immediately rejected on /api/orders/my (403/401)
        String buyerToken = loginAndGetToken("buyer1", "123456");
        mockMvc.perform(get("/api/orders/my").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk());

        // Find buyer1 userId (4) and toggle off
        MvcResult usersRes = mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        long buyerId = -1;
        for (JsonNode u : objectMapper.readTree(usersRes.getResponse().getContentAsString())) {
            if ("buyer1".equals(u.get("username").asText())) {
                buyerId = u.get("id").asLong();
                break;
            }
        }
        mockMvc.perform(put("/api/admin/users/" + buyerId + "/toggle-status")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // Previously issued JWT must now fail immediately!
        mockMvc.perform(get("/api/orders/my").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden());

        // Re-enable buyer1
        mockMvc.perform(put("/api/admin/users/" + buyerId + "/toggle-status")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void profileUpdate_changePassword_phoneValidationAndAdminCacheClear() throws Exception {
        // 1. Invalid phone format rejected on checkout
        mockMvc.perform(post("/api/orders/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" +
                                "\"customerName\":\"Khách Test\"," +
                                "\"customerPhone\":\"12345\"," +
                                "\"customerAddress\":\"Hà Nội\"," +
                                "\"items\":[{\"productId\":2,\"quantity\":1}]" +
                                "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Số điện thoại")));

        // 2. Profile update & password change for buyer1 (then revert cleanly)
        String buyerToken = loginAndGetToken("buyer1", "123456");
        mockMvc.perform(put("/api/auth/profile")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Nguyễn Minh Thư\",\"phone\":\"0912345678\",\"address\":\"Quận 3, TP.HCM\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Nguyễn Minh Thư"))
                .andExpect(jsonPath("$.phone").value("0912345678"));

        // Wrong current password rejected
        mockMvc.perform(put("/api/auth/change-password")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"wrongpass\",\"newPassword\":\"newpass123\"}"))
                .andExpect(status().isBadRequest());

        // Valid password change succeeds, then login with new password works, then revert back to 123456
        mockMvc.perform(put("/api/auth/change-password")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"123456\",\"newPassword\":\"newpass123\"}"))
                .andExpect(status().isOk());

        String newToken = loginAndGetToken("buyer1", "newpass123");
        mockMvc.perform(put("/api/auth/change-password")
                        .header("Authorization", "Bearer " + newToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"newpass123\",\"newPassword\":\"123456\"}"))
                .andExpect(status().isOk());

        // 3. Admin infra-status & clear Redis cache endpoints
        String adminToken = loginAndGetToken("admin", "123456");
        mockMvc.perform(get("/api/admin/infra-status")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mysql.status").value("UP"));

        mockMvc.perform(post("/api/admin/cache/clear")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", containsString("Redis")));
    }
}
