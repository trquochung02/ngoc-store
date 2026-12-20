package com.ngocstore.notification.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

@Service
@Slf4j
public class NotificationDispatcher {

    public static final String TOPIC_ORDER_CREATED = "ngoc.orders.created";
    public static final String TOPIC_PAYMENT_VERIFIED = "ngoc.payments.verified";
    public static final String TOPIC_SHIPPING_UPDATED = "ngoc.shipping.updated";
    private static final int MAX_RECENT_EVENTS = 50;

    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate = new RestTemplate();
    private final ExecutorService telegramExecutor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "notif-telegram-worker");
        t.setDaemon(true);
        return t;
    });

    @Value("${app.notification.telegram.bot-token:}")
    private String telegramBotToken;

    @Value("${app.notification.telegram.chat-id:}")
    private String telegramChatId;

    @Value("${app.kafka.enabled:true}")
    private boolean kafkaEnabled;

    @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
    private String bootstrapServers;

    private final AtomicLong consumedEvents = new AtomicLong(0);
    private final AtomicLong telegramSent = new AtomicLong(0);
    private final AtomicLong telegramFailed = new AtomicLong(0);
    private volatile String lastEventTopic = null;
    private volatile String lastEventAt = null;
    private final Deque<Map<String, Object>> recentEvents = new ConcurrentLinkedDeque<>();

    public NotificationDispatcher(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> processEvent(String topic, String rawPayload) {
        consumedEvents.incrementAndGet();
        lastEventTopic = topic;
        lastEventAt = LocalDateTime.now().toString();

        try {
            Map<String, Object> data = objectMapper.readValue(rawPayload, new TypeReference<>() {});
            String orderCode = String.valueOf(data.getOrDefault("orderCode", "N/A"));
            String eventType = String.valueOf(data.getOrDefault("eventType", topic));
            String maskedPhone = maskPhone(data.get("customerPhone"));

            String fullMessage = buildFullMessage(topic, orderCode, data);
            String safeSummary = buildSafeSummary(topic, orderCode, data, maskedPhone);

            log.info("[NOTIFICATION-MS] topic={} eventType={} orderCode={} -> {}",
                    topic, eventType, orderCode, safeSummary);

            Map<String, Object> record = new LinkedHashMap<>();
            record.put("topic", topic);
            record.put("eventType", eventType);
            record.put("orderCode", orderCode);
            record.put("summary", safeSummary);
            record.put("processedAt", lastEventAt);

            recentEvents.addFirst(record);
            while (recentEvents.size() > MAX_RECENT_EVENTS) {
                recentEvents.pollLast();
            }

            dispatchTelegramAsync(fullMessage);
            return record;
        } catch (Exception e) {
            log.error("[NOTIFICATION-MS] Failed to parse Kafka event from {}: {}", topic, e.getMessage());
            return Map.of("topic", topic, "error", e.getMessage());
        }
    }

    public Map<String, Object> getHealthStatus() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("service", "notification-service");
        status.put("status", "UP");
        status.put("kafkaEnabled", kafkaEnabled);
        status.put("bootstrapServers", bootstrapServers);
        status.put("telegramConfigured", isTelegramConfigured());
        status.put("consumedEvents", consumedEvents.get());
        status.put("telegramSent", telegramSent.get());
        status.put("telegramFailed", telegramFailed.get());
        status.put("lastEventTopic", lastEventTopic);
        status.put("lastEventAt", lastEventAt);
        status.put("topics", List.of(TOPIC_ORDER_CREATED, TOPIC_PAYMENT_VERIFIED, TOPIC_SHIPPING_UPDATED));
        return status;
    }

    public List<Map<String, Object>> getRecentEvents(int limit) {
        int cap = Math.max(1, Math.min(limit, MAX_RECENT_EVENTS));
        List<Map<String, Object>> result = new ArrayList<>(cap);
        for (Map<String, Object> ev : recentEvents) {
            result.add(ev);
            if (result.size() >= cap) break;
        }
        return result;
    }

    private String buildFullMessage(String topic, String orderCode, Map<String, Object> data) {
        return switch (topic) {
            case TOPIC_ORDER_CREATED -> String.format(
                    "💎 ĐƠN HÀNG MỚI [%s]\n🏪 Shop: %s (%s)\n👤 Khách: %s - %s\n💰 Tổng tiền: %s\n⏳ Giữ chỗ độc bản 15 phút chờ quét VietQR.",
                    orderCode, data.get("shopName"), data.get("salerName"),
                    data.get("customerName"), data.get("customerPhone"), formatVnd(data.get("totalAmount")));
            case TOPIC_PAYMENT_VERIFIED -> String.format(
                    "💰 ĐỐI SOÁT NGÂN HÀNG [%s] — %s\n🏪 Shop: %s (STK: %s)\n💵 Nhận: %s | Tổng đã thu: %s / %s\n🧾 Ref: %s | 👤 Khách: %s - %s",
                    orderCode, data.get("status"), data.get("shopName"), data.get("bankAccount"),
                    formatVnd(data.get("receivedAmount")), formatVnd(data.get("paidAmount")),
                    formatVnd(data.get("totalAmount")), data.get("referenceNumber"),
                    data.get("customerName"), data.get("customerPhone"));
            case TOPIC_SHIPPING_UPDATED -> String.format(
                    "🚚 CẬP NHẬT VẬN ĐƠN [%s]\n📦 Trạng thái: %s\n🏷️ ĐVVC: %s | Mã VĐ: %s\n👤 Khách: %s - %s",
                    orderCode, data.get("shippingStatus"),
                    data.getOrDefault("shippingCarrier", "Chưa cập nhật"),
                    data.getOrDefault("trackingNumber", "Chưa cập nhật"),
                    data.get("customerName"), data.get("customerPhone"));
            default -> "🔔 Sự kiện " + data.getOrDefault("eventType", topic) + " cho đơn " + orderCode;
        };
    }

    private String buildSafeSummary(String topic, String orderCode, Map<String, Object> data, String maskedPhone) {
        return switch (topic) {
            case TOPIC_ORDER_CREATED -> String.format(
                    "Đơn mới %s | Shop: %s | Khách: %s (%s) | Tổng: %s",
                    orderCode, data.get("shopName"), data.get("customerName"),
                    maskedPhone, formatVnd(data.get("totalAmount")));
            case TOPIC_PAYMENT_VERIFIED -> String.format(
                    "Đối soát %s [%s] | Shop: %s | Nhận: %s | Ref: %s",
                    orderCode, data.get("status"), data.get("shopName"),
                    formatVnd(data.get("receivedAmount")), data.get("referenceNumber"));
            case TOPIC_SHIPPING_UPDATED -> String.format(
                    "Vận đơn %s -> %s | ĐVVC: %s | Mã: %s",
                    orderCode, data.get("shippingStatus"),
                    data.getOrDefault("shippingCarrier", "—"),
                    data.getOrDefault("trackingNumber", "—"));
            default -> "Sự kiện " + topic + " (" + orderCode + ")";
        };
    }

    private boolean isTelegramConfigured() {
        return telegramBotToken != null && !telegramBotToken.isBlank()
                && telegramChatId != null && !telegramChatId.isBlank();
    }

    private void dispatchTelegramAsync(String text) {
        if (!isTelegramConfigured()) return;
        telegramExecutor.submit(() -> {
            try {
                String url = "https://api.telegram.org/bot" + telegramBotToken.trim() + "/sendMessage";
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                Map<String, Object> body = Map.of("chat_id", telegramChatId.trim(), "text", text);
                restTemplate.postForEntity(url, new HttpEntity<>(body, headers), String.class);
                telegramSent.incrementAndGet();
            } catch (Exception e) {
                telegramFailed.incrementAndGet();
                log.warn("[NOTIFICATION-MS] Telegram send failed: {}", e.getMessage());
            }
        });
    }

    private String maskPhone(Object rawPhone) {
        if (rawPhone == null) return "***";
        String p = String.valueOf(rawPhone).trim();
        if (p.length() < 6) return "***";
        return p.substring(0, 3) + "****" + p.substring(p.length() - 3);
    }

    private String formatVnd(Object rawAmount) {
        if (rawAmount == null) return "0 đ";
        try {
            BigDecimal bd = new BigDecimal(String.valueOf(rawAmount));
            NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
            return nf.format(bd) + " đ";
        } catch (Exception e) {
            return rawAmount + " đ";
        }
    }

    @PreDestroy
    public void shutdown() {
        telegramExecutor.shutdownNow();
    }
}
