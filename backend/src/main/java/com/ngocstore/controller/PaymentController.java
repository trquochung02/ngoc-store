package com.ngocstore.controller;

import com.ngocstore.dto.BankWebhookRequest;
import com.ngocstore.dto.SimulatePaymentRequest;
import com.ngocstore.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * Exposes public runtime payment capability flags (e.g. whether demo simulation is enabled).
     */
    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> getPaymentConfig() {
        return ResponseEntity.ok(Map.of(
                "allowSimulate", paymentService.isSimulateAllowed()
        ));
    }

    /**
     * Webhook called by SePay / Casso / Bank Gateway when money arrives.
     * Secured via Webhook API Key in Authorization ("Apikey <key>"), "secure-token", or "X-Webhook-Secret".
     */
    @PostMapping("/webhook")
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

    /**
     * Simulated bank transfer endpoint (only active when app.payment.allow-simulate=true).
     */
    @PostMapping("/simulate")
    public ResponseEntity<Map<String, Object>> simulatePayment(@RequestBody SimulatePaymentRequest request) {
        return ResponseEntity.ok(paymentService.simulatePayment(request));
    }
}
