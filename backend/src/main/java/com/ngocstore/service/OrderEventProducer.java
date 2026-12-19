package com.ngocstore.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ngocstore.config.KafkaTopicConfig;
import com.ngocstore.entity.Order;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Publishes domain events (Order Created, Payment Verified, Shipping Updated) to Apache Kafka.
 * Falls back cleanly to direct notification logging when Kafka is disabled (e.g. unit tests).
 */
@Service
@Slf4j
public class OrderEventProducer {

    @Value("${app.kafka.enabled:false}")
    private boolean kafkaEnabled;

    @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
    private String bootstrapServers;

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    private final AtomicLong publishedCount = new AtomicLong(0);
    private final AtomicLong consumedCount = new AtomicLong(0);
    private volatile String lastEventTopic = null;
    private volatile String lastEventAt = null;

    public OrderEventProducer(
            @Autowired(required = false) KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            NotificationService notificationService) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.notificationService = notificationService;
    }

    public void publishOrderCreated(Order order) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("eventType", "ORDER_CREATED");
        event.put("orderCode", order.getOrderCode());
        event.put("shopName", order.getSaler() != null ? order.getSaler().getShopName() : "N/A");
        event.put("salerName", order.getSaler() != null ? order.getSaler().getFullName() : "N/A");
        event.put("customerName", order.getCustomerName());
        event.put("customerPhone", order.getCustomerPhone());
        event.put("totalAmount", order.getTotalAmount());
        event.put("timestamp", LocalDateTime.now().toString());

        if (!send(KafkaTopicConfig.TOPIC_ORDER_CREATED, order.getOrderCode(), event)) {
            notificationService.notifyOrderCreated(order);
        }
    }

    public void publishPaymentVerified(Order order, String status, BigDecimal receivedAmount, BigDecimal remainingAmount, String refNo) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("eventType", "PAYMENT_" + status);
        event.put("status", status);
        event.put("orderCode", order.getOrderCode());
        event.put("shopName", order.getSaler() != null ? order.getSaler().getShopName() : "N/A");
        event.put("bankAccount", order.getSaler() != null ? order.getSaler().getBankAccountNo() : "N/A");
        event.put("receivedAmount", receivedAmount);
        event.put("paidAmount", order.getPaidAmount());
        event.put("totalAmount", order.getTotalAmount());
        event.put("remainingAmount", remainingAmount);
        event.put("referenceNumber", refNo);
        event.put("customerName", order.getCustomerName());
        event.put("customerPhone", order.getCustomerPhone());
        event.put("timestamp", LocalDateTime.now().toString());

        if (!send(KafkaTopicConfig.TOPIC_PAYMENT_VERIFIED, order.getOrderCode(), event)) {
            if ("PARTIAL".equals(status)) {
                notificationService.notifyPartialPayment(order, receivedAmount, remainingAmount);
            } else {
                notificationService.notifyPaymentConfirmed(order, receivedAmount, refNo);
            }
        }
    }

    public void publishShippingUpdated(Order order) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("eventType", "SHIPPING_UPDATED");
        event.put("orderCode", order.getOrderCode());
        event.put("shippingStatus", order.getShippingStatus().name());
        event.put("shippingCarrier", order.getShippingCarrier());
        event.put("trackingNumber", order.getTrackingNumber());
        event.put("customerName", order.getCustomerName());
        event.put("customerPhone", order.getCustomerPhone());
        event.put("timestamp", LocalDateTime.now().toString());

        if (!send(KafkaTopicConfig.TOPIC_SHIPPING_UPDATED, order.getOrderCode(), event)) {
            notificationService.notifyShippingUpdated(order);
        }
    }

    public void recordConsumed(String topic) {
        consumedCount.incrementAndGet();
        lastEventTopic = topic;
        lastEventAt = LocalDateTime.now().toString();
    }

    public Map<String, Object> getHealthStatus() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("enabled", kafkaEnabled);
        info.put("bootstrapServers", bootstrapServers);
        info.put("status", kafkaEnabled && kafkaTemplate != null ? "UP" : "DISABLED");
        info.put("topics", List.of(
                KafkaTopicConfig.TOPIC_ORDER_CREATED,
                KafkaTopicConfig.TOPIC_PAYMENT_VERIFIED,
                KafkaTopicConfig.TOPIC_SHIPPING_UPDATED
        ));
        info.put("publishedEvents", publishedCount.get());
        info.put("consumedEvents", consumedCount.get());
        info.put("lastEventTopic", lastEventTopic);
        info.put("lastEventAt", lastEventAt);
        return info;
    }

    private boolean send(String topic, String key, Map<String, Object> payload) {
        if (!kafkaEnabled || kafkaTemplate == null) {
            return false;
        }
        try {
            String json = objectMapper.writeValueAsString(payload);
            kafkaTemplate.send(topic, key, json).whenComplete((res, ex) -> {
                if (ex != null) {
                    log.error("[KAFKA] Failed to send event to topic={} key={}: {}", topic, key, ex.getMessage());
                } else {
                    publishedCount.incrementAndGet();
                    log.info("[KAFKA] Published event to topic={} partition={} offset={} key={}",
                            topic,
                            res.getRecordMetadata().partition(),
                            res.getRecordMetadata().offset(),
                            key);
                }
            });
            return true;
        } catch (Exception e) {
            log.warn("[KAFKA] Error publishing event to {}: {}", topic, e.getMessage());
            return false;
        }
    }
}
