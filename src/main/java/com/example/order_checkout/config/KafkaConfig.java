package com.example.order_checkout.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    /** Topic for all order events (order.confirmed, order.refunded). */
    public static final String ORDER_EVENTS_TOPIC = "order-events";

    /** Spring creates this topic in Kafka at startup if it isn't there yet. */
    @Bean
    public NewTopic orderEventsTopic() {
        return TopicBuilder.name(ORDER_EVENTS_TOPIC)
                .partitions(1)
                .replicas(1)
                .build();
    }
}
