package com.nexusgrid.order.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexusgrid.order.domain.OutboxEvent;
import com.nexusgrid.order.infrastructure.OutboxEventRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    @Mock OutboxEventRepository outboxRepo;
    @Mock KafkaTemplate<String, String> kafka;

    OutboxPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new OutboxPublisher(outboxRepo, kafka, new SimpleMeterRegistry());
    }

    @Test
    void publish_sendsAndMarksPublished_onSuccess() throws Exception {
        var evt = new OutboxEvent(UUID.randomUUID(), "nexusgrid.order.created",
                                  "agg-1", "OrderCreatedEvent", "{}");
        when(outboxRepo.findPendingEvents(any(Pageable.class))).thenReturn(List.of(evt));
        var sendFuture = new CompletableFuture<SendResult<String, String>>();
        sendFuture.complete(new SendResult<>(new ProducerRecord<>("t", "k", "v"),
            new org.apache.kafka.clients.producer.RecordMetadata(new TopicPartition("t", 0), 0L, 0L, 0L, 0L, 0, 0)));
        when(kafka.send(anyString(), anyString(), anyString())).thenReturn(sendFuture);
        when(outboxRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        publisher.publish();

        assertThat(evt.isPublished()).isTrue();
        assertThat(evt.getAttempts()).isZero();
        verify(kafka).send(eq(evt.getTopic()), eq(evt.getAggregateId()), eq(evt.getPayload()));
        verify(outboxRepo).save(evt);
    }

    @Test
    void publish_recordsFailure_whenKafkaThrows() throws Exception {
        var evt = new OutboxEvent(UUID.randomUUID(), "nexusgrid.order.created",
                                  "agg-1", "OrderCreatedEvent", "{}");
        when(outboxRepo.findPendingEvents(any(Pageable.class))).thenReturn(List.of(evt));
        var failed = new CompletableFuture<SendResult<String, String>>();
        failed.completeExceptionally(new RuntimeException("broker down"));
        when(kafka.send(anyString(), anyString(), anyString())).thenReturn(failed);
        when(outboxRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        publisher.publish();

        assertThat(evt.isPublished()).isFalse();
        assertThat(evt.getAttempts()).isEqualTo(1);
        assertThat(evt.getLastError()).contains("broker down");
    }

    @Test
    void publish_noPendingEvents_isNoop() {
        when(outboxRepo.findPendingEvents(any(Pageable.class))).thenReturn(List.of());

        publisher.publish();

        verify(outboxRepo, never()).save(any());
        verifyNoInteractions(kafka);
    }
}
