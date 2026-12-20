package com.ngocstore.notification.consumer;

import com.ngocstore.notification.service.NotificationDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class DomainEventConsumer {

    private final NotificationDispatcher dispatcher;

    @KafkaListener(
            topics = {
                    NotificationDispatcher.TOPIC_ORDER_CREATED,
                    NotificationDispatcher.TOPIC_PAYMENT_VERIFIED,
                    NotificationDispatcher.TOPIC_SHIPPING_UPDATED
            },
            groupId = "${spring.kafka.consumer.group-id:ngoc-notification-service-group}"
    )
    public void onDomainEvent(ConsumerRecord<String, String> record) {
        log.debug("[KAFKA-MS] Received topic={} partition={} offset={} key={}",
                record.topic(), record.partition(), record.offset(), record.key());
        dispatcher.processEvent(record.topic(), record.value());
    }
}
