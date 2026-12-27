package com.edgareldy.springmicroservicestutorial.orderservice.config;

import com.edgareldy.springmicroservicestutorial.orderservice.event.NotificationFailedEvent;
import com.edgareldy.springmicroservicestutorial.orderservice.event.OrderConfirmedEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.adapter.RecordFilterStrategy;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Kafka listener wiring: each Saga listener keeps only its own outcome event from
 * notification-events, and a record that still fails after three retries goes to the
 * dead-letter topic.
 * <p>
 * Created by Edgar Muhamyangabo on 12/27/26
 * Author : Edgar Muhamyangabo
 * Date : 12/27/26
 * Project : spring-microservices-tutorial
 */
@Configuration
public class KafkaListenerConfig {

    @Bean
    public CommonErrorHandler kafkaErrorHandler(KafkaOperations<?, ?> kafkaOperations) {
        return new DefaultErrorHandler(new DeadLetterPublishingRecoverer(kafkaOperations), new FixedBackOff(1000L, 3));
    }

    @Bean
    public RecordFilterStrategy<String, Object> orderConfirmedOnly() {
        return record -> !(record.value() instanceof OrderConfirmedEvent);
    }

    @Bean
    public RecordFilterStrategy<String, Object> notificationFailedOnly() {
        return record -> !(record.value() instanceof NotificationFailedEvent);
    }
}
