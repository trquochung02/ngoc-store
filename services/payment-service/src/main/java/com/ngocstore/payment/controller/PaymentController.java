package com.ngocstore.payment.controller;

import com.ngocstore.payment.dto.BankWebhookRequest;
import com.ngocstore.payment.dto.SimulatePaymentRequest;
import com.ngocstore.payment.entity.BankTransaction;
import com.ngocstore.payment.service.PaymentGatewayService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentGatewayService paymentService;

    @Value("${app.internal.secret:NGOC_INTERNAL_MS_SECRET_2026}")
    private String internalSecret;

    @GetMapping("/api/payment/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(paymentService.getHealthStatus());
    }

    @GetMapping("/api/payment/config")
    public ResponseEntity<Map<String, Object>> getPaymentConfig() {
        return ResponseEntity.ok(Map.of("allowSimulate", paymentService.isSimulateAllowed()));
    }

    @PostMapping("/api/payment/webhook")
    public ResponseEntity<Map<String, Object>> handleBankWebhook(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "secure-token", required = false) String secureToken,
            @RequestHeader(value = "X-Webhook-Secret", required = false) String customSecret,
            @RequestBody BankWebhookRequest request) {
        if (!paymentService.verifyWebhookSecret(authorization, secureToken, customSecret)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "success", false,
                    "code", "UNAUTHORIZED_WEBHOOK",
                    "message", "Webhook API Key không hợp lệ hoặc bị thiếu!"
            ));
        }
        return ResponseEntity.ok(paymentService.processBankWebhook(request));
    }

    @PostMapping("/api/payment/simulate")
    public ResponseEntity<Map<String, Object>> simulatePayment(@RequestBody SimulatePaymentRequest request) {
        return ResponseEntity.ok(paymentService.simulatePayment(request));
    }

    @GetMapping("/api/admin/transactions")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<BankTransaction>> getAllTransactions() {
        return ResponseEntity.ok(paymentService.getAllTransactions());
    }

    @PostMapping("/internal/payment/vietqr")
    public ResponseEntity<Map<String, String>> generateVietQr(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @RequestBody Map<String, Object> body) {
        if (secret == null || !internalSecret.equals(secret.trim())) {
            throw new SecurityException("Unauthorized internal microservice call!");
        }
        String bankCode = body.get("bankCode") != null ? String.valueOf(body.get("bankCode")) : "MB";
        String accountNo = body.get("accountNo") != null ? String.valueOf(body.get("accountNo")) : "";
        String accountName = body.get("accountName") != null ? String.valueOf(body.get("accountName")) : "";
        BigDecimal amount = body.get("amount") != null ? new BigDecimal(String.valueOf(body.get("amount"))) : BigDecimal.ZERO;
        String orderCode = body.get("orderCode") != null ? String.valueOf(body.get("orderCode")) : "";

        String qrUrl = paymentService.generateVietQrUrl(bankCode, accountNo, accountName, amount, orderCode);
        return ResponseEntity.ok(Map.of("qrUrl", qrUrl));
    }
}
