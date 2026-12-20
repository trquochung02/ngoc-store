package com.ngocstore.payment.service;

import com.ngocstore.payment.dto.BankWebhookRequest;
import com.ngocstore.payment.dto.SimulatePaymentRequest;
import com.ngocstore.payment.entity.BankTransaction;
import com.ngocstore.payment.repository.BankTransactionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Slf4j
public class PaymentGatewayService {

    private static final String WEBHOOK_DEDUP_PREFIX = "ngoc:webhook:ref:";
    private static final Pattern ORDER_CODE_PATTERN = Pattern.compile("(NGOC[0-9A-Z]+)", Pattern.CASE_INSENSITIVE);

    private final BankTransactionRepository bankTransactionRepository;
    private final StringRedisTemplate redisTemplate;

    @Value("${app.payment.webhook-api-key:NGOC_WEBHOOK_DEV_KEY_2026}")
    private String webhookApiKey;

    @Value("${app.payment.allow-simulate:true}")
    private boolean allowSimulate;

    @Value("${app.redis.enabled:false}")
    private boolean redisEnabled;

    @Value("${app.services.order-url:http://order-service:8086}")
    private String orderServiceUrl;

    @Value("${app.internal.secret:NGOC_INTERNAL_MS_SECRET_2026}")
    private String internalSecret;

    public PaymentGatewayService(
            BankTransactionRepository bankTransactionRepository,
            @Autowired(required = false) StringRedisTemplate redisTemplate) {
        this.bankTransactionRepository = bankTransactionRepository;
        this.redisTemplate = redisTemplate;
    }

    public boolean isSimulateAllowed() {
        return allowSimulate;
    }

    public boolean verifyWebhookSecret(String authorizationHeader, String secureTokenHeader, String customSecretHeader) {
        if (webhookApiKey == null || webhookApiKey.isBlank()) return false;
        String expected = webhookApiKey.trim();
        if (authorizationHeader != null && !authorizationHeader.isBlank()) {
            String token = authorizationHeader.trim();
            if (token.toLowerCase().startsWith("apikey ")) token = token.substring(7).trim();
            else if (token.toLowerCase().startsWith("bearer ")) token = token.substring(7).trim();
            if (expected.equals(token)) return true;
        }
        if (secureTokenHeader != null && expected.equals(secureTokenHeader.trim())) return true;
        return customSecretHeader != null && expected.equals(customSecretHeader.trim());
    }

    public String generateVietQrUrl(String bankCode, String accountNo, String accountName, BigDecimal amount, String orderCode) {
        if (accountNo == null || accountNo.isBlank()) {
            throw new IllegalArgumentException("Người bán chưa cấu hình số tài khoản ngân hàng nhận VietQR!");
        }
        String bCode = (bankCode != null && !bankCode.isBlank()) ? bankCode.trim() : "MB";
        String accNo = accountNo.trim();
        String accName = (accountName != null && !accountName.isBlank()) ? accountName.trim() : "NGOC QUY STORE";
        String encodedName = URLEncoder.encode(accName, StandardCharsets.UTF_8);
        String encodedInfo = URLEncoder.encode(orderCode, StandardCharsets.UTF_8);
        long roundedAmount = amount != null ? amount.max(BigDecimal.ZERO).longValue() : 0L;
        return String.format("https://img.vietqr.io/image/%s-%s-compact2.png?amount=%d&addInfo=%s&accountName=%s",
                bCode, accNo, roundedAmount, encodedInfo, encodedName);
    }

    @Transactional
    public Map<String, Object> processBankWebhook(BankWebhookRequest request) {
        String rawContent = request.getContent() != null ? request.getContent() : request.getTransactionContent();
        if (rawContent == null) rawContent = "";

        BigDecimal amount = request.getTransferAmount() != null ? request.getTransferAmount() : request.getAmountIn();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return result(false, "INVALID_AMOUNT", "Số tiền giao dịch không hợp lệ!");
        }

        String refNo = request.getReferenceNumber() != null && !request.getReferenceNumber().isBlank()
                ? request.getReferenceNumber().trim()
                : (request.getReferenceCode() != null && !request.getReferenceCode().isBlank()
                    ? request.getReferenceCode().trim()
                    : (request.getId() != null ? "TX_" + request.getId() : "WH_" + System.currentTimeMillis()));

        String gateway = request.getGateway() != null ? request.getGateway() : "BANK_WEBHOOK";
        String receivedAccount = request.getAccountNumber();

        if (!markWebhookRefIfAbsent(refNo) || bankTransactionRepository.existsByReferenceNumber(refNo)) {
            return result(true, "DUPLICATE", "Giao dịch " + refNo + " đã được xử lý trước đó.");
        }

        String matchedCode = extractOrderCode(rawContent);
        if (matchedCode == null && request.getReferenceCode() != null) {
            matchedCode = extractOrderCode(request.getReferenceCode());
        }

        if (matchedCode == null) {
            bankTransactionRepository.save(BankTransaction.builder()
                    .orderCode("UNMATCHED")
                    .amount(amount)
                    .bankAccount(receivedAccount != null ? receivedAccount : "N/A")
                    .gateway(gateway)
                    .status("UNMATCHED")
                    .referenceNumber(refNo)
                    .transactionContent(rawContent)
                    .transactionTime(LocalDateTime.now())
                    .build());
            return result(false, "UNMATCHED", "Không tìm thấy mã đơn NGOC trong nội dung chuyển khoản (đã lưu nhật ký đối soát).");
        }

        return delegateReconcileToOrderService(matchedCode, amount, receivedAccount, gateway, refNo, rawContent);
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public Map<String, Object> simulatePayment(SimulatePaymentRequest request) {
        if (!allowSimulate) {
            throw new SecurityException("Chức năng giả lập thanh toán đã bị tắt ở môi trường Production!");
        }
        if (request.getOrderCode() == null || request.getOrderCode().isBlank()) {
            throw new IllegalArgumentException("Thiếu mã đơn hàng!");
        }
        String code = request.getOrderCode().trim().toUpperCase();
        Map<String, Object> order = fetchOrderSnapshot(code);
        if (order == null) {
            throw new IllegalArgumentException("Không tìm thấy đơn hàng: " + code);
        }
        BigDecimal amount = request.getAmount() != null
                ? request.getAmount()
                : new BigDecimal(String.valueOf(order.get("totalAmount")));
        String expectedAcc = order.get("bankAccountNo") != null ? String.valueOf(order.get("bankAccountNo")) : null;
        String refNo = "MOCK_" + System.currentTimeMillis() + "_" + (int) (Math.random() * 1000);
        String gateway = request.getSenderBank() != null ? request.getSenderBank() : "MOCK_BANK_SIM";

        return delegateReconcileToOrderService(code, amount, expectedAcc, gateway, refNo, "Thanh toan don hang " + code);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> delegateReconcileToOrderService(
            String orderCode, BigDecimal amount, String receivedAccount, String gateway, String refNo, String content) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderCode", orderCode);
        payload.put("amount", amount);
        payload.put("receivedAccount", receivedAccount);
        payload.put("gateway", gateway);
        payload.put("referenceNumber", refNo);
        payload.put("content", content);

        Map<String, Object> reconcileRes;
        try {
            RestTemplate rt = buildRestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-Internal-Secret", internalSecret);
            String base = orderServiceUrl.endsWith("/") ? orderServiceUrl.substring(0, orderServiceUrl.length() - 1) : orderServiceUrl;
            ResponseEntity<Map> resp = rt.postForEntity(
                    base + "/internal/orders/reconcile",
                    new HttpEntity<>(payload, headers),
                    Map.class);
            reconcileRes = resp.getBody() != null ? resp.getBody() : result(false, "ORDER_SERVICE_EMPTY", "Order service không phản hồi!");
        } catch (Exception e) {
            log.error("[PAYMENT-MS] Failed calling order-service reconcile for {}: {}", orderCode, e.getMessage());
            reconcileRes = result(false, "ORDER_UNREACHABLE", "Không kết nối được order-service để đối soát: " + e.getMessage());
        }

        String ledgerStatus = String.valueOf(reconcileRes.getOrDefault("txStatus", reconcileRes.getOrDefault("code", "UNMATCHED")));
        Long orderId = reconcileRes.get("orderId") instanceof Number n ? n.longValue() : null;
        BigDecimal expectedAmt = reconcileRes.get("expectedAmount") != null
                ? new BigDecimal(String.valueOf(reconcileRes.get("expectedAmount")))
                : null;
        String resolvedAcc = receivedAccount != null ? receivedAccount
                : (reconcileRes.get("expectedAccount") != null ? String.valueOf(reconcileRes.get("expectedAccount")) : "N/A");

        bankTransactionRepository.save(BankTransaction.builder()
                .orderId(orderId)
                .orderCode(orderCode)
                .amount(amount)
                .expectedAmount(expectedAmt)
                .bankAccount(resolvedAcc)
                .gateway(gateway)
                .status(ledgerStatus)
                .referenceNumber(refNo)
                .transactionContent(content)
                .transactionTime(LocalDateTime.now())
                .build());

        return reconcileRes;
    }

    public List<BankTransaction> getAllTransactions() {
        return bankTransactionRepository.findAllByOrderByTransactionTimeDesc();
    }

    public Map<String, Object> getHealthStatus() {
        return Map.of(
                "service", "payment-service",
                "status", "UP",
                "transactionsLogged", bankTransactionRepository.count(),
                "allowSimulate", allowSimulate,
                "redisIdempotencyEnabled", redisEnabled
        );
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fetchOrderSnapshot(String orderCode) {
        try {
            RestTemplate rt = buildRestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Internal-Secret", internalSecret);
            String base = orderServiceUrl.endsWith("/") ? orderServiceUrl.substring(0, orderServiceUrl.length() - 1) : orderServiceUrl;
            ResponseEntity<Map> resp = rt.exchange(
                    base + "/internal/orders/code/" + orderCode,
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    Map.class);
            return resp.getBody();
        } catch (Exception e) {
            return null;
        }
    }

    private boolean markWebhookRefIfAbsent(String refNo) {
        if (!redisEnabled || redisTemplate == null || refNo == null || refNo.isBlank()) return true;
        try {
            Boolean ok = redisTemplate.opsForValue().setIfAbsent(WEBHOOK_DEDUP_PREFIX + refNo.trim(), "1", Duration.ofHours(24));
            return Boolean.TRUE.equals(ok);
        } catch (Exception e) {
            return true;
        }
    }

    private RestTemplate buildRestTemplate() {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(3000);
        f.setReadTimeout(5000);
        return new RestTemplate(f);
    }

    private String extractOrderCode(String text) {
        if (text == null) return null;
        Matcher m = ORDER_CODE_PATTERN.matcher(text);
        return m.find() ? m.group(1).toUpperCase() : null;
    }

    private Map<String, Object> result(boolean success, String code, String message) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("success", success);
        m.put("code", code);
        m.put("message", message);
        return m;
    }
}
