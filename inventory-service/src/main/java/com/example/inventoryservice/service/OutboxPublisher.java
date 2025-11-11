package com.example.inventoryservice.service;

import com.example.inventoryservice.model.DeadLetter;
import com.example.inventoryservice.model.Outbox;
import com.example.inventoryservice.repository.DeadLetterRepository;
import com.example.inventoryservice.repository.OutboxRepository;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class OutboxPublisher {
  private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

  private final OutboxRepository outboxRepository;
  private final DeadLetterRepository deadLetterRepository;
  private final KafkaTemplate<String, String> kafkaTemplate;
  private final MeterRegistry meterRegistry;

  private final int maxRetries;
  private final String defaultTopic;

  public OutboxPublisher(
      OutboxRepository outboxRepository,
      DeadLetterRepository deadLetterRepository,
      KafkaTemplate<String, String> kafkaTemplate,
      MeterRegistry meterRegistry,
      @Value("${saga.outbox.max-retries:5}") int maxRetries,
      @Value("${saga.outbox.topic:integration-events}") String defaultTopic) {
    this.outboxRepository = outboxRepository;
    this.deadLetterRepository = deadLetterRepository;
    this.kafkaTemplate = kafkaTemplate;
    this.meterRegistry = meterRegistry;
    this.maxRetries = maxRetries;
    this.defaultTopic = defaultTopic;
  }

  @Scheduled(fixedDelayString = "${saga.outbox.poll-ms:2000}")
  public void publishPending() {
    outboxRepository
        .findAllBySentFalseOrderByCreatedAtAsc()
        .concatMap(this::publishOne)
        .onErrorContinue((ex, o) -> {})
        .subscribe();
  }

  private Mono<Outbox> publishOne(Outbox outbox) {
    String topic = outbox.getTopic() != null ? outbox.getTopic() : defaultTopic;

    CompletableFuture<?> future =
        kafkaTemplate.send(new ProducerRecord<>(topic, outbox.getAggregateId(), outbox.getPayload()));

    return Mono.fromFuture(future)
        .then(Mono.defer(() -> {
          outbox.setSent(true);
          outbox.setSentAt(Instant.now());
          meterRegistry.counter("outbox.sent", "service", "inventory-service").increment();
          return outboxRepository.save(outbox);
        }))
        .onErrorResume(ex -> {
          int retries = outbox.getRetries() + 1;
          outbox.setRetries(retries);
          meterRegistry.counter("outbox.send_failed", "service", "inventory-service").increment();
          if (retries >= maxRetries) {
            log.error(
                "Outbox id={} reached max retries ({}). Moving to dead-letter.",
                outbox.getId(),
                retries,
                ex);
            DeadLetter dl = DeadLetter.of(outbox, ex.toString());
            meterRegistry.counter("outbox.dead_letter", "service", "inventory-service").increment();
            return deadLetterRepository
                .save(dl)
                .then(outboxRepository.delete(outbox))
                .then(Mono.empty());
          }
          return outboxRepository.save(outbox);
        });
  }
}
