package com.ngocstore.service;

import com.ngocstore.dto.BankWebhookRequest;
import com.ngocstore.dto.SimulatePaymentRequest;
import com.ngocstore.entity.*;
import com.ngocstore.repository.BankTransactionRepository;
import com.ngocstore.repository.OrderRepository;
import com.ngocstore.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final BankTransactionRepository bankTransactionRepository;
    private final RedisCacheService redisCacheService;
    private final OrderEventProducer orderEventProducer;

    @Value("${app.payment.webhook-api-key:NGOC_WEBHOOK_DEV_KEY_2026}")
    private String webhookApiKey;

    @Value("${app.payment.allow-simulate:true}")
    private boolean allowSimulate;

    private static final Pattern ORDER_CODE_PATTERN = Pattern.compile("(NGOC[0-9A-Z]+)", Pattern.CASE_INSENSITIVE);

    public boolean isSimulateAllowed() {
        return allowSimulate;
    }

    /**
     * Validates incoming Webhook API key from SePay ("Authorization: Apikey <key>"),
     * Casso ("secure-token: <key>"), or custom header ("X-Webhook-Secret: <key>").
     */
    public boolean verifyWebhookSecret(String authorizationHeader, String secureTokenHeader, String customSecretHeader) {
        if (webhookApiKey == null || webhookApiKey.isBlank()) {
            log.warn("Webhook API key is not configured!");
            return false;
        }
        String expected = webhookApiKey.trim();

        if (authorizationHeader != null && !authorizationHeader.isBlank()) {
            String token = authorizationHeader.trim();
            if (token.toLowerCase().startsWith("apikey ")) {
                token = token.substring(7).trim();
            } else if (token.toLowerCase().startsWith("bearer ")) {
                token = token.substring(7).trim();
            }
            if (expected.equals(token)) return true;
        }
        if (secureTokenHeader != null && expected.equals(secureTokenHeader.trim())) {
            return true;
        }
        if (customSecretHeader != null && expected.equals(customSecretHeader.trim())) {
            return true;
        }
        return false;
    }

    /**
     * Generate dynamic VietQR image URL with Order code and amount.
     */
    public String generateVietQrUrl(String bankCode, String accountNo, String accountName, BigDecimal amount, String orderCode) {
        if (accountNo == null || accountNo.isBlank()) {
            throw new IllegalArgumentException("Người bán chưa cấu hình số tài khoản ngân hàng nhận VietQR!");
        }
        try {
            String bCode = (bankCode != null && !bankCode.isBlank()) ? bankCode.trim() : "MB";
            String accNo = accountNo.trim();
            String accName = (accountName != null && !accountName.isBlank()) ? accountName.trim() : "NGOC QUY STORE";

            String encodedName = URLEncoder.encode(accName, StandardCharsets.UTF_8);
            String encodedInfo = URLEncoder.encode(orderCode, StandardCharsets.UTF_8);

            long roundedAmount = amount != null ? amount.max(BigDecimal.ZERO).longValue() : 0L;

            return String.format("https://img.vietqr.io/image/%s-%s-compact2.png?amount=%d&addInfo=%s&accountName=%s",
                    bCode, accNo, roundedAmount, encodedInfo, encodedName);
        } catch (Exception e) {
            log.error("Error creating VietQR URL", e);
            return "";
        }
    }

    /**
     * Process incoming Bank Webhook notification (SePay, Casso, or custom Bank API).
     */
    @Transactional
    public Map<String, Object> processBankWebhook(BankWebhookRequest request) {
        log.info("Received bank webhook payload: {}", request);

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

        // 1. Idempotency check (fast atomic Redis SETNX first, backed by MySQL unique reference check)
        if (!redisCacheService.markWebhookRefIfAbsent(refNo) || bankTransactionRepository.existsByReferenceNumber(refNo)) {
            log.info("Duplicate bank webhook ignored for referenceNumber={}", refNo);
            return result(true, "DUPLICATE", "Giao dịch " + refNo + " đã được xử lý trước đó.");
        }

        // 2. Extract order code
        String matchedCode = extractOrderCode(rawContent);
        if (matchedCode == null && request.getReferenceCode() != null) {
            matchedCode = extractOrderCode(request.getReferenceCode());
        }

        if (matchedCode == null) {
            // Always record unmatched transactions for manual Admin reconciliation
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
            log.warn("Unmatched bank transaction logged (ref={}): {}", refNo, rawContent);
            return result(false, "UNMATCHED", "Không tìm thấy mã đơn NGOC trong nội dung chuyển khoản (đã lưu nhật ký đối soát).");
        }

        return reconcilePayment(matchedCode, amount, receivedAccount, gateway, refNo, rawContent, true);
    }

    /**
     * Simulate a bank transfer (dev/testing mode only).
     */
    @Transactional
    public Map<String, Object> simulatePayment(SimulatePaymentRequest request) {
        if (!allowSimulate) {
            throw new SecurityException("Chức năng giả lập thanh toán đã bị tắt ở môi trường Production!");
        }
        if (request.getOrderCode() == null || request.getOrderCode().isBlank()) {
            throw new IllegalArgumentException("Thiếu mã đơn hàng!");
        }
        Order order = orderRepository.findByOrderCode(request.getOrderCode().trim())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng: " + request.getOrderCode()));

        BigDecimal amount = request.getAmount() != null ? request.getAmount() : order.getTotalAmount();
        String expectedSalerAccount = order.getSaler() != null ? order.getSaler().getBankAccountNo() : null;
        String refNo = "MOCK_" + System.currentTimeMillis() + "_" + (int) (Math.random() * 1000);

        log.info("Simulating bank payment for order={} amount={} to salerAccount={}",
                order.getOrderCode(), amount, expectedSalerAccount);

        return reconcilePayment(
                order.getOrderCode(),
                amount,
                expectedSalerAccount,
                request.getSenderBank() != null ? request.getSenderBank() : "MOCK_BANK_SIM",
                refNo,
                "Thanh toan don hang " + order.getOrderCode(),
                true
        );
    }

    /**
     * Core reconciliation engine:
     * 1) Validates order existence
     * 2) Validates Saler receiving bank account number (when provided)
     * 3) Accumulates paidAmount (supports partial / multi-transfer payments)
     * 4) Re-reserves stock if order had previously expired and been restored
     * 5) Records EVERY transaction into bank_transactions for audit trail
     */
    @Transactional
    public Map<String, Object> reconcilePayment(
            String orderCode,
            BigDecimal amount,
            String receivedAccount,
            String gateway,
            String refNo,
            String content,
            boolean checkAccountMatch
    ) {
        Optional<Order> orderOpt = orderRepository.findByOrderCode(orderCode);
        if (orderOpt.isEmpty()) {
            bankTransactionRepository.save(BankTransaction.builder()
                    .orderCode(orderCode)
                    .amount(amount)
                    .bankAccount(receivedAccount != null ? receivedAccount : "N/A")
                    .gateway(gateway)
                    .status("UNMATCHED")
                    .referenceNumber(refNo)
                    .transactionContent(content)
                    .transactionTime(LocalDateTime.now())
                    .build());
            return result(false, "ORDER_NOT_FOUND", "Không tìm thấy đơn hàng: " + orderCode);
        }

        Order order = orderOpt.get();
        String expectedAccount = order.getSaler() != null ? order.getSaler().getBankAccountNo() : null;

        // Verify receiving Saler bank account number when webhook provides accountNumber
        if (checkAccountMatch
                && receivedAccount != null && !receivedAccount.isBlank()
                && expectedAccount != null && !expectedAccount.isBlank()) {
            String normReceived = normalizeAccount(receivedAccount);
            String normExpected = normalizeAccount(expectedAccount);
            if (!normReceived.equals(normExpected)) {
                bankTransactionRepository.save(BankTransaction.builder()
                        .order(order)
                        .orderCode(orderCode)
                        .amount(amount)
                        .expectedAmount(order.getTotalAmount())
                        .bankAccount(receivedAccount)
                        .gateway(gateway)
                        .status("ACCOUNT_MISMATCH")
                        .referenceNumber(refNo)
                        .transactionContent(content + " [Expected STK: " + expectedAccount + "]")
                        .transactionTime(LocalDateTime.now())
                        .build());
                log.error("Account mismatch for order {}: received={} expected={}", orderCode, receivedAccount, expectedAccount);
                return result(false, "ACCOUNT_MISMATCH",
                        "Số tài khoản nhận tiền (" + receivedAccount + ") không khớp STK Saler (" + expectedAccount + ")!");
            }
        }

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            bankTransactionRepository.save(BankTransaction.builder()
                    .order(order)
                    .orderCode(orderCode)
                    .amount(amount)
                    .expectedAmount(order.getTotalAmount())
                    .bankAccount(receivedAccount != null ? receivedAccount : expectedAccount)
                    .gateway(gateway)
                    .status("OVERPAID")
                    .referenceNumber(refNo)
                    .transactionContent(content + " [Đơn đã PAID trước đó]")
                    .transactionTime(LocalDateTime.now())
                    .build());
            return result(true, "ALREADY_PAID", "Đơn hàng " + orderCode + " đã được thanh toán đủ trước đó.");
        }

        BigDecimal previousPaid = order.getPaidAmount() != null ? order.getPaidAmount() : BigDecimal.ZERO;
        BigDecimal newPaidTotal = previousPaid.add(amount);
        order.setPaidAmount(newPaidTotal);

        BigDecimal remaining = order.getTotalAmount().subtract(newPaidTotal);

        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            // Partial payment: record in DB, update status to PARTIAL, regenerate QR for remaining balance!
            order.setPaymentStatus(PaymentStatus.PARTIAL);
            // Extend expiration by 15 minutes so customer has time to transfer the remaining balance
            order.setExpiresAt(LocalDateTime.now().plusMinutes(15));
            if (order.getSaler() != null) {
                order.setQrCodeUrl(generateVietQrUrl(
                        order.getSaler().getBankCode(),
                        order.getSaler().getBankAccountNo(),
                        order.getSaler().getBankAccountName(),
                        remaining,
                        order.getOrderCode()
                ));
            }
            orderRepository.save(order);

            bankTransactionRepository.save(BankTransaction.builder()
                    .order(order)
                    .orderCode(orderCode)
                    .amount(amount)
                    .expectedAmount(order.getTotalAmount())
                    .bankAccount(receivedAccount != null ? receivedAccount : expectedAccount)
                    .gateway(gateway)
                    .status("PARTIAL")
                    .referenceNumber(refNo)
                    .transactionContent(content)
                    .transactionTime(LocalDateTime.now())
                    .build());

            redisCacheService.evictOrderStatus(orderCode);
            orderEventProducer.publishPaymentVerified(order, "PARTIAL", amount, remaining, refNo);
            Map<String, Object> res = result(true, "PARTIAL",
                    "Đã nhận " + amount.longValue() + "đ. Còn thiếu " + remaining.longValue() + "đ để hoàn tất đơn hàng.");
            res.put("paidAmount", newPaidTotal);
            res.put("remainingAmount", remaining);
            return res;
        }

        // Full amount received (newPaidTotal >= totalAmount)
        // If the order had previously expired and stock was restored, attempt to re-deduct stock cleanly
        if (Boolean.TRUE.equals(order.getStockRestored()) && order.getItems() != null) {
            for (OrderItem item : order.getItems()) {
                if (item.getProduct() != null) {
                    Product p = productRepository.findByIdForUpdate(item.getProduct().getId()).orElse(null);
                    if (p != null && p.getStock() != null) {
                        int nextStock = Math.max(0, p.getStock() - item.getQuantity());
                        p.setStock(nextStock);
                        if (nextStock == 0) p.setStatus("SOLD_OUT");
                        productRepository.save(p);
                    }
                }
            }
            order.setStockRestored(false);
        }

        order.setPaymentStatus(PaymentStatus.PAID);
        order.setPaidAt(LocalDateTime.now());
        if (order.getShippingStatus() == ShippingStatus.PENDING || order.getShippingStatus() == ShippingStatus.CANCELLED) {
            order.setShippingStatus(ShippingStatus.CONFIRMED);
        }
        orderRepository.save(order);

        String txStatus = remaining.compareTo(BigDecimal.ZERO) < 0 ? "OVERPAID" : "MATCHED";
        bankTransactionRepository.save(BankTransaction.builder()
                .order(order)
                .orderCode(orderCode)
                .amount(amount)
                .expectedAmount(order.getTotalAmount())
                .bankAccount(receivedAccount != null ? receivedAccount : expectedAccount)
                .gateway(gateway)
                .status(txStatus)
                .referenceNumber(refNo)
                .transactionContent(content)
                .transactionTime(LocalDateTime.now())
                .build());

        redisCacheService.evictOrderStatus(orderCode);
        orderEventProducer.publishPaymentVerified(order, txStatus, amount, BigDecimal.ZERO, refNo);
        log.info("Order {} verified as PAID (txStatus={}, totalPaid={})", orderCode, txStatus, newPaidTotal);
        return result(true, txStatus, "Xác nhận tiền đã về đủ tài khoản người bán thành công!");
    }

    private String normalizeAccount(String acc) {
        return acc.replaceAll("[^0-9A-Za-z]", "").toUpperCase();
    }

    private String extractOrderCode(String text) {
        if (text == null) return null;
        Matcher matcher = ORDER_CODE_PATTERN.matcher(text);
        if (matcher.find()) {
            return matcher.group(1).toUpperCase();
        }
        return null;
    }

    private Map<String, Object> result(boolean success, String code, String message) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("success", success);
        map.put("code", code);
        map.put("message", message);
        return map;
    }
}
