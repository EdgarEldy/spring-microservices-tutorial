package com.edgareldy.springmicroservicestutorial.notificationservice.config;

import com.edgareldy.springmicroservicestutorial.notificationservice.event.OrderCreatedEvent;
import com.edgareldy.springmicroservicestutorial.notificationservice.event.PasswordResetRequestedEvent;
import com.edgareldy.springmicroservicestutorial.notificationservice.event.UserRegisteredEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.adapter.RecordFilterStrategy;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Kafka listener wiring: each listener keeps only the event type it handles, since a topic
 * carries several, and a record that still fails after three retries goes to the dead-letter
 * topic.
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
    public RecordFilterStrategy<String, Object> orderCreatedOnly() {
        return record -> !(record.value() instanceof OrderCreatedEvent);
    }

    @Bean
    public RecordFilterStrategy<String, Object> userRegisteredOnly() {
        return record -> !(record.value() instanceof UserRegisteredEvent);
    }

    @Bean
    public RecordFilterStrategy<String, Object> passwordResetRequestedOnly() {
        return record -> !(record.value() instanceof PasswordResetRequestedEvent);
    }
}
