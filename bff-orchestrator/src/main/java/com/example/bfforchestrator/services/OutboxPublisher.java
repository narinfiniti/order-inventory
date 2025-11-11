package com.example.bfforchestrator.services;

import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import com.example.bfforchestrator.model.Outbox;
import com.example.bfforchestrator.repository.OutboxRepository;
import com.example.bfforchestrator.repository.DeadLetterRepository;
import com.example.bfforchestrator.model.DeadLetter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import reactor.util.retry.Retry;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class OutboxPublisher {
  private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

  private final OutboxRepository outboxRepository;
  private final KafkaTemplate<String, String> kafkaTemplate;
  private final DeadLetterRepository deadLetterRepository;
  private final MeterRegistry meterRegistry;
  private final AtomicLong outboxPending = new AtomicLong(0);

  public OutboxPublisher(
      OutboxRepository outboxRepository,
      KafkaTemplate<String, String> kafkaTemplate,
      DeadLetterRepository deadLetterRepository,
      MeterRegistry meterRegistry,
      @Value("${saga.outbox.concurrency:8}") int concurrency,
      @Value("${saga.outbox.max-retries:5}") int maxRetries,
      @Value("${saga.outbox.retry-backoff-ms:500}") long retryBackoffMs,
      @Value("${saga.outbox.max-backoff-ms:5000}") long maxBackoffMs) {
    this.outboxRepository = outboxRepository;
    this.kafkaTemplate = kafkaTemplate;
    this.deadLetterRepository = deadLetterRepository;
    this.meterRegistry = meterRegistry;
    this.concurrency = concurrency;
    this.maxRetries = maxRetries;
    this.retryBackoffMs = retryBackoffMs;
    this.maxBackoffMs = maxBackoffMs;
    // register gauge
    this.meterRegistry.gauge("saga.outbox.pending", outboxPending);
  }

  private final int concurrency;
  private final int maxRetries;
  private final long retryBackoffMs;
  private final long maxBackoffMs;

  @Scheduled(fixedDelayString = "${saga.outbox.poll-ms:2000}")
  public void publishPending() {
    // Reactive pipeline: convert kafka send futures to Mono and persist outbox
    // result.
    // Limit concurrency and prefer non-blocking Reactor integration.
    outboxRepository
        .findAllBySentFalseOrderByCreatedAtAsc()
        .flatMap(
            outbox -> sendToKafka(outbox)
                .flatMap(
                    sendResult -> {
                      outbox.setSent(true);
                      outbox.setSentAt(Instant.now());
                      return outboxRepository.save(outbox);
                    })
                .onErrorResume(
                    ex -> {
                      // increment retry counter; if exceeds maxRetries, mark as failed/dead-letter
                      outbox.setRetries(outbox.getRetries() + 1);
                      if (outbox.getRetries() >= maxRetries) {
                        log.error("Outbox id={} reached max retries, moving to dead-letter", outbox.getId());
                        DeadLetter dl = DeadLetter.of(outbox, ex.toString());
                        return deadLetterRepository
                            .save(dl)
                            .then(outboxRepository.delete(outbox))
                            .then(Mono.empty());
                      }
                      return outboxRepository.save(outbox);
                    }),
            concurrency)
        .subscribe(
            saved -> log.debug("Outbox processed id={}", saved.getId()),
            err -> log.error("Outbox publisher pipeline error", err));
  }

  private Mono<SendResult<String, String>> sendToKafka(Outbox outbox) {
    // kafkaTemplate.send returns a CompletableFuture; exceptions are handled asynchronously.
    CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(outbox.getTopic(), outbox.getPayload());

    Mono<SendResult<String, String>> sendMono = Mono.fromFuture(future);

    // apply a single retry with backoff before bubbling up error
    return sendMono.retryWhen(getRetrySpec());
  }

  private Retry getRetrySpec() {
    return Retry.backoff(1, Duration.ofMillis(retryBackoffMs))
                .maxBackoff(Duration.ofMillis(maxBackoffMs));
  }

  @Scheduled(fixedDelayString = "${saga.outbox.metrics-ms:5000}")
  public void updateMetrics() {
    outboxRepository.countBySentFalse().subscribe(count -> outboxPending.set(count));
  }
}
