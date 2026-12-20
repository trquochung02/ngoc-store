package com.ngocstore.order.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ngocstore.order.dto.OrderDtos;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Inter-service HTTP client for catalog-service, auth-service, and payment-service
 * authenticated with shared X-Internal-Secret.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderServiceClients {

    private final ObjectMapper objectMapper;

    @Value("${app.internal.secret:NGOC_INTERNAL_MS_SECRET_2026}")
    private String internalSecret;

    @Value("${app.services.catalog-url:http://catalog-service:8082}")
    private String catalogUrl;

    @Value("${app.services.auth-url:http://auth-service:8081}")
    private String authUrl;

    @Value("${app.services.payment-url:http://payment-service:8083}")
    private String paymentUrl;

    private RestTemplate rt() {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(3000);
        f.setReadTimeout(5000);
        return new RestTemplate(f);
    }

    private HttpHeaders internalHeaders() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.set("X-Internal-Secret", internalSecret);
        return h;
    }

    public List<OrderDtos.ReservedItemSnapshot> reserveStock(List<OrderDtos.CartItemDto> items) {
        try {
            ResponseEntity<String> resp = rt().postForEntity(
                    clean(catalogUrl) + "/internal/stock/reserve",
                    new HttpEntity<>(Map.of("items", items), internalHeaders()),
                    String.class);
            return objectMapper.readValue(resp.getBody(), new TypeReference<>() {});
        } catch (HttpClientErrorException ex) {
            throw new IllegalArgumentException(extractMessage(ex.getResponseBodyAsString(), "Không thể giữ chỗ tồn kho sản phẩm!"));
        } catch (Exception ex) {
            throw new RuntimeException("Không kết nối được catalog-service để giữ chỗ tồn kho: " + ex.getMessage());
        }
    }

    public void restoreStock(List<OrderDtos.CartItemDto> items) {
        if (items == null || items.isEmpty()) return;
        try {
            rt().postForEntity(
                    clean(catalogUrl) + "/internal/stock/restore",
                    new HttpEntity<>(Map.of("items", items), internalHeaders()),
                    String.class);
        } catch (Exception ex) {
            log.error("[ORDER-MS] CRITICAL: Failed compensating stock restore on catalog-service: {}", ex.getMessage());
        }
    }

    public OrderDtos.SalerSnapshot fetchSaler(Long salerId) {
        try {
            ResponseEntity<OrderDtos.SalerSnapshot> resp = rt().exchange(
                    clean(authUrl) + "/internal/users/" + salerId,
                    HttpMethod.GET,
                    new HttpEntity<>(internalHeaders()),
                    OrderDtos.SalerSnapshot.class);
            return resp.getBody();
        } catch (Exception ex) {
            throw new IllegalArgumentException("Không tìm thấy thông tin cửa hàng Saler #" + salerId);
        }
    }

    @SuppressWarnings("unchecked")
    public String generateVietQrUrl(String bankCode, String accountNo, String accountName, BigDecimal amount, String orderCode) {
        if (accountNo == null || accountNo.isBlank()) {
            throw new IllegalArgumentException("Cửa hàng chưa cấu hình số tài khoản ngân hàng VietQR!");
        }
        try {
            Map<String, Object> body = Map.of(
                    "bankCode", bankCode != null ? bankCode : "MB",
                    "accountNo", accountNo,
                    "accountName", accountName != null ? accountName : "NGOC QUY STORE",
                    "amount", amount != null ? amount : BigDecimal.ZERO,
                    "orderCode", orderCode
            );
            ResponseEntity<Map> resp = rt().postForEntity(
                    clean(paymentUrl) + "/internal/payment/vietqr",
                    new HttpEntity<>(body, internalHeaders()),
                    Map.class);
            if (resp.getBody() != null && resp.getBody().get("qrUrl") != null) {
                return String.valueOf(resp.getBody().get("qrUrl"));
            }
        } catch (Exception e) {
            log.warn("Fallback local VietQR URL generation (payment-service unreachable): {}", e.getMessage());
        }
        String bCode = (bankCode != null && !bankCode.isBlank()) ? bankCode.trim() : "MB";
        String accName = (accountName != null && !accountName.isBlank()) ? accountName.trim() : "NGOC QUY STORE";
        long rounded = amount != null ? amount.max(BigDecimal.ZERO).longValue() : 0L;
        return String.format("https://img.vietqr.io/image/%s-%s-compact2.png?amount=%d&addInfo=%s&accountName=%s",
                bCode, accountNo.trim(), rounded,
                URLEncoder.encode(orderCode, StandardCharsets.UTF_8),
                URLEncoder.encode(accName, StandardCharsets.UTF_8));
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> fetchAdminUserStats() {
        try {
            ResponseEntity<Map> resp = rt().exchange(
                    clean(authUrl) + "/internal/users/stats",
                    HttpMethod.GET,
                    new HttpEntity<>(internalHeaders()),
                    Map.class);
            return resp.getBody() != null ? resp.getBody() : Map.of();
        } catch (Exception e) {
            return Map.of();
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> fetchAdminCatalogStats() {
        try {
            ResponseEntity<Map> resp = rt().exchange(
                    clean(catalogUrl) + "/internal/stats/admin",
                    HttpMethod.GET,
                    new HttpEntity<>(internalHeaders()),
                    Map.class);
            return resp.getBody() != null ? resp.getBody() : Map.of();
        } catch (Exception e) {
            return Map.of();
        }
    }

    @SuppressWarnings("unchecked")
    public long fetchSalerProductCount(Long salerId) {
        try {
            ResponseEntity<Map> resp = rt().exchange(
                    clean(catalogUrl) + "/internal/stats/saler/" + salerId,
                    HttpMethod.GET,
                    new HttpEntity<>(internalHeaders()),
                    Map.class);
            Object v = resp.getBody() != null ? resp.getBody().get("totalProducts") : 0;
            return v instanceof Number n ? n.longValue() : 0L;
        } catch (Exception e) {
            return 0L;
        }
    }

    private String extractMessage(String body, String fallback) {
        try {
            Map<?, ?> m = objectMapper.readValue(body, Map.class);
            if (m != null && m.get("message") != null) return String.valueOf(m.get("message"));
        } catch (Exception ignored) {
        }
        return fallback;
    }

    private String clean(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
