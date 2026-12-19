package com.ngocstore.service;

import com.ngocstore.entity.Order;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Map;

/**
 * Sends real-time operational notifications (Telegram Bot / log) for order creation,
 * payment confirmation, partial payment alerts, and shipping tracking updates.
 */
@Service
@Slf4j
public class NotificationService {

    @Value("${app.notification.telegram.bot-token:}")
    private String telegramBotToken;

    @Value("${app.notification.telegram.chat-id:}")
    private String telegramChatId;

    private final RestTemplate restTemplate = new RestTemplate();

    public void notifyOrderCreated(Order order) {
        String msg = String.format(
                "💎 ĐƠN HÀNG MỚI [%s]\n" +
                "🏪 Shop: %s (%s)\n" +
                "👤 Khách: %s - %s\n" +
                "💰 Tổng tiền: %s\n" +
                "⏳ Giữ chỗ tồn kho 15 phút chờ quét VietQR.",
                order.getOrderCode(),
                order.getSaler() != null ? order.getSaler().getShopName() : "N/A",
                order.getSaler() != null ? order.getSaler().getFullName() : "N/A",
                order.getCustomerName(),
                order.getCustomerPhone(),
                formatVnd(order.getTotalAmount())
        );
        log.info("[NOTIFY] {}", msg.replace("\n", " | "));
        sendTelegramAsync(msg);
    }

    public void notifyPaymentConfirmed(Order order, BigDecimal receivedAmount, String refNo) {
        String msg = String.format(
                "✅ ĐÃ NHẬN ĐỦ TIỀN [%s]\n" +
                "🏪 Shop thụ hưởng: %s (STK: %s)\n" +
                "💵 Số tiền về: %s (Tổng đã thu: %s / %s)\n" +
                "🧾 Mã tham chiếu NH: %s\n" +
                "👤 Khách: %s - %s",
                order.getOrderCode(),
                order.getSaler() != null ? order.getSaler().getShopName() : "N/A",
                order.getSaler() != null ? order.getSaler().getBankAccountNo() : "N/A",
                formatVnd(receivedAmount),
                formatVnd(order.getPaidAmount()),
                formatVnd(order.getTotalAmount()),
                refNo,
                order.getCustomerName(),
                order.getCustomerPhone()
        );
        log.info("[NOTIFY] {}", msg.replace("\n", " | "));
        sendTelegramAsync(msg);
    }

    public void notifyPartialPayment(Order order, BigDecimal receivedAmount, BigDecimal remainingAmount) {
        String msg = String.format(
                "⚠️ THANH TOÁN CHƯA ĐỦ [%s]\n" +
                "💵 Vừa nhận: %s | Đã nhận tổng: %s\n" +
                "❗ Còn thiếu: %s (Tổng đơn: %s)\n" +
                "👤 Khách: %s - %s",
                order.getOrderCode(),
                formatVnd(receivedAmount),
                formatVnd(order.getPaidAmount()),
                formatVnd(remainingAmount),
                formatVnd(order.getTotalAmount()),
                order.getCustomerName(),
                order.getCustomerPhone()
        );
        log.warn("[NOTIFY] {}", msg.replace("\n", " | "));
        sendTelegramAsync(msg);
    }

    public void notifyShippingUpdated(Order order) {
        String msg = String.format(
                "🚚 CẬP NHẬT GIAO HÀNG [%s]\n" +
                "📦 Trạng thái: %s\n" +
                "🏷️ ĐVVC: %s | Mã vận đơn: %s\n" +
                "👤 Khách: %s - %s",
                order.getOrderCode(),
                order.getShippingStatus(),
                order.getShippingCarrier() != null ? order.getShippingCarrier() : "Chưa cập nhật",
                order.getTrackingNumber() != null ? order.getTrackingNumber() : "Chưa cập nhật",
                order.getCustomerName(),
                order.getCustomerPhone()
        );
        log.info("[NOTIFY] {}", msg.replace("\n", " | "));
        sendTelegramAsync(msg);
    }

    public void sendRawAlert(String text) {
        log.info("[NOTIFY-ASYNC] {}", text);
        sendTelegramAsync(text);
    }

    private void sendTelegramAsync(String text) {
        if (telegramBotToken == null || telegramBotToken.isBlank()
                || telegramChatId == null || telegramChatId.isBlank()) {
            return;
        }
        Thread worker = new Thread(() -> {
            try {
                String url = "https://api.telegram.org/bot" + telegramBotToken.trim() + "/sendMessage";
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                Map<String, Object> body = Map.of(
                        "chat_id", telegramChatId.trim(),
                        "text", text
                );
                restTemplate.postForEntity(url, new HttpEntity<>(body, headers), String.class);
            } catch (Exception e) {
                log.warn("Failed to send Telegram notification: {}", e.getMessage());
            }
        }, "telegram-notify");
        worker.setDaemon(true);
        worker.start();
    }

    private String formatVnd(BigDecimal amount) {
        if (amount == null) return "0 đ";
        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        return nf.format(amount) + " đ";
    }
}
