package com.ngocstore.order.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ngocstore.order.config.SecurityAndKafkaConfig;
import com.ngocstore.order.entity.Order;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

@Service
@Slf4j
public class OrderKafkaProducer {

    @Value("${app.kafka.enabled:false}")
    private boolean kafkaEnabled;

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final AtomicLong publishedCount = new AtomicLong(0);

    public OrderKafkaProducer(
            @Autowired(required = false) KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public long getPublishedCount() {
        return publishedCount.get();
    }

    public void publishOrderCreated(Order order) {
        Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("eventType", "ORDER_CREATED");
        ev.put("orderCode", order.getOrderCode());
        ev.put("shopName", order.getShopName());
        ev.put("salerName", order.getSalerName());
        ev.put("customerName", order.getCustomerName());
        ev.put("customerPhone", order.getCustomerPhone());
        ev.put("totalAmount", order.getTotalAmount());
        ev.put("timestamp", LocalDateTime.now().toString());
        send(SecurityAndKafkaConfig.TOPIC_ORDER_CREATED, order.getOrderCode(), ev);
    }

    public void publishPaymentVerified(Order order, String status, BigDecimal receivedAmount, BigDecimal remainingAmount, String refNo) {
        Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("eventType", "PAYMENT_" + status);
        ev.put("status", status);
        ev.put("orderCode", order.getOrderCode());
        ev.put("shopName", order.getShopName());
        ev.put("bankAccount", order.getBankAccountNo());
        ev.put("receivedAmount", receivedAmount);
        ev.put("paidAmount", order.getPaidAmount());
        ev.put("totalAmount", order.getTotalAmount());
        ev.put("remainingAmount", remainingAmount);
        ev.put("referenceNumber", refNo);
        ev.put("customerName", order.getCustomerName());
        ev.put("customerPhone", order.getCustomerPhone());
        ev.put("timestamp", LocalDateTime.now().toString());
        send(SecurityAndKafkaConfig.TOPIC_PAYMENT_VERIFIED, order.getOrderCode(), ev);
    }

    public void publishShippingUpdated(Order order) {
        Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("eventType", "SHIPPING_UPDATED");
        ev.put("orderCode", order.getOrderCode());
        ev.put("shippingStatus", order.getShippingStatus().name());
        ev.put("shippingCarrier", order.getShippingCarrier());
        ev.put("trackingNumber", order.getTrackingNumber());
        ev.put("customerName", order.getCustomerName());
        ev.put("customerPhone", order.getCustomerPhone());
        ev.put("timestamp", LocalDateTime.now().toString());
        send(SecurityAndKafkaConfig.TOPIC_SHIPPING_UPDATED, order.getOrderCode(), ev);
    }

    private void send(String topic, String key, Map<String, Object> payload) {
        if (!kafkaEnabled || kafkaTemplate == null) return;
        try {
            String json = objectMapper.writeValueAsString(payload);
            kafkaTemplate.send(topic, key, json).whenComplete((res, ex) -> {
                if (ex != null) log.error("[ORDER-MS][KAFKA] Send failed topic={} key={}: {}", topic, key, ex.getMessage());
                else publishedCount.incrementAndGet();
            });
        } catch (Exception e) {
            log.warn("[ORDER-MS][KAFKA] Error serializing event: {}", e.getMessage());
        }
    }
}
