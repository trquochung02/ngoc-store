package com.ngocstore.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaTopicConfig {

    public static final String TOPIC_ORDER_CREATED = "ngoc.orders.created";
    public static final String TOPIC_PAYMENT_VERIFIED = "ngoc.payments.verified";
    public static final String TOPIC_SHIPPING_UPDATED = "ngoc.shipping.updated";

    @Bean
    public NewTopic orderCreatedTopic() {
        return TopicBuilder.name(TOPIC_ORDER_CREATED).partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic paymentVerifiedTopic() {
        return TopicBuilder.name(TOPIC_PAYMENT_VERIFIED).partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic shippingUpdatedTopic() {
        return TopicBuilder.name(TOPIC_SHIPPING_UPDATED).partitions(1).replicas(1).build();
    }
}
