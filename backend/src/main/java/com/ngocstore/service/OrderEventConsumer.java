package com.ngocstore.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ngocstore.config.KafkaTopicConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Asynchronous Apache Kafka Consumer processing order, payment, and shipping events.
 * Automatically disabled when extracted into standalone notification-service
 * (app.microservices.notification-extracted=true).
 */
@Service
@ConditionalOnExpression("${app.kafka.enabled:false} and !${app.microservices.notification-extracted:false}")
@RequiredArgsConstructor
@Slf4j
public class OrderEventConsumer {

    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;
    private final OrderEventProducer orderEventProducer;

    @KafkaListener(
            topics = {
                    KafkaTopicConfig.TOPIC_ORDER_CREATED,
                    KafkaTopicConfig.TOPIC_PAYMENT_VERIFIED,
                    KafkaTopicConfig.TOPIC_SHIPPING_UPDATED
            },
            groupId = "${spring.kafka.consumer.group-id:ngoc-store-group}"
    )
    public void onDomainEvent(ConsumerRecord<String, String> record) {
        String topic = record.topic();
        orderEventProducer.recordConsumed(topic);
        try {
            Map<String, Object> data = objectMapper.readValue(record.value(), new TypeReference<>() {});
            String orderCode = String.valueOf(data.getOrDefault("orderCode", "N/A"));
            String eventType = String.valueOf(data.getOrDefault("eventType", topic));

            log.info("[KAFKA-CONSUMER] Processed topic={} partition={} offset={} key={} eventType={}",
                    topic, record.partition(), record.offset(), record.key(), eventType);

            String summary = switch (topic) {
                case KafkaTopicConfig.TOPIC_ORDER_CREATED -> String.format(
                        "💎 [Kafka] ĐƠN MỚI %s | Shop: %s | Khách: %s (%s) | Tổng: %s đ",
                        orderCode, data.get("shopName"), data.get("customerName"),
                        data.get("customerPhone"), data.get("totalAmount"));
                case KafkaTopicConfig.TOPIC_PAYMENT_VERIFIED -> String.format(
                        "💰 [Kafka] ĐỐI SOÁT %s [%s] | Shop: %s | Nhận: %s đ | Ref: %s",
                        orderCode, data.get("status"), data.get("shopName"),
                        data.get("receivedAmount"), data.get("referenceNumber"));
                case KafkaTopicConfig.TOPIC_SHIPPING_UPDATED -> String.format(
                        "🚚 [Kafka] GIAO HÀNG %s -> %s | ĐVVC: %s | Mã VĐ: %s",
                        orderCode, data.get("shippingStatus"), data.get("shippingCarrier"),
                        data.get("trackingNumber"));
                default -> "[Kafka] Event " + eventType + " for " + orderCode;
            };

            notificationService.sendRawAlert(summary);
        } catch (Exception e) {
            log.error("[KAFKA-CONSUMER] Error handling record from {}: {}", topic, e.getMessage());
        }
    }
}
