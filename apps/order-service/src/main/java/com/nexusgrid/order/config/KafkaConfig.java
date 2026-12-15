package com.nexusgrid.order.config;

import com.nexusgrid.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.*;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

import java.util.HashMap;
import java.util.Map;

/**
 * Kafka configuration for the order-service.
 *
 * <p>Topics are created with 3 partitions (scales to 3 consumer instances).
 * Dead-letter topics hold messages that exceeded the max retry attempts.
 * Consumer uses MANUAL_IMMEDIATE acknowledgement for at-least-once delivery.
 */
@Configuration
@EnableKafka
public class KafkaConfig {

    @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
    private String bootstrapServers;

    // ── Topics ─────────────────────────────────────────────────────────────

    @Bean public NewTopic orderCreatedTopic() {
        return TopicBuilder.name(Topics.ORDER_CREATED).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic orderConfirmedTopic() {
        return TopicBuilder.name(Topics.ORDER_CONFIRMED).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic orderCancelledTopic() {
        return TopicBuilder.name(Topics.ORDER_CANCELLED).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic inventoryReserveTopic() {
        return TopicBuilder.name(Topics.INVENTORY_RESERVE).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic inventoryReservedTopic() {
        return TopicBuilder.name(Topics.INVENTORY_RESERVED).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic inventoryReserveFailedTopic() {
        return TopicBuilder.name(Topics.INVENTORY_RESERVE_FAILED).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic inventoryReleaseTopic() {
        return TopicBuilder.name(Topics.INVENTORY_RELEASE).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic paymentRequestTopic() {
        return TopicBuilder.name(Topics.PAYMENT_REQUEST).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic paymentProcessedTopic() {
        return TopicBuilder.name(Topics.PAYMENT_PROCESSED).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic notificationSendTopic() {
        return TopicBuilder.name(Topics.NOTIFICATION_SEND).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic dlqOrderTopic() {
        return TopicBuilder.name(Topics.DLQ_ORDER).partitions(1).replicas(1).build();
    }
    @Bean public NewTopic dlqInventoryTopic() {
        return TopicBuilder.name(Topics.DLQ_INVENTORY).partitions(1).replicas(1).build();
    }
    @Bean public NewTopic dlqPaymentTopic() {
        return TopicBuilder.name(Topics.DLQ_PAYMENT).partitions(1).replicas(1).build();
    }
    @Bean public NewTopic dlqNotificationTopic() {
        return TopicBuilder.name(Topics.DLQ_NOTIFICATION).partitions(1).replicas(1).build();
    }

    // ── Producer ───────────────────────────────────────────────────────────

    @Bean
    public ProducerFactory<String, String> producerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        props.put(ProducerConfig.RETRIES_CONFIG, 3);
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
        props.put(ProducerConfig.LINGER_MS_CONFIG, 5);
        props.put(ProducerConfig.BATCH_SIZE_CONFIG, 16384);
        return new DefaultKafkaProducerFactory<>(props);
    }

    @Bean
    public KafkaTemplate<String, String> kafkaTemplate() {
        return new KafkaTemplate<>(producerFactory());
    }

    // ── Consumer ───────────────────────────────────────────────────────────

    @Bean
    public ConsumerFactory<String, String> consumerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 100);
        return new DefaultKafkaConsumerFactory<>(props);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory() {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, String>();
        factory.setConsumerFactory(consumerFactory());
        factory.setConcurrency(3);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);

        // Exponential back-off: 1s, 2s, 4s, 8s — then dead-letter
        var backoff = new ExponentialBackOffWithMaxRetries(4);
        backoff.setInitialInterval(1_000L);
        backoff.setMultiplier(2.0);
        backoff.setMaxInterval(30_000L);

        var errorHandler = new DefaultErrorHandler(backoff);
        factory.setCommonErrorHandler(errorHandler);

        return factory;
    }
}
