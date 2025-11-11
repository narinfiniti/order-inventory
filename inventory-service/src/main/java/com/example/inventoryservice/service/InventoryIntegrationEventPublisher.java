package com.example.inventoryservice.service;

import com.example.inventoryservice.model.Outbox;
import com.example.inventoryservice.repository.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import com.example.shared.events.inventory.InventoryReservationCompletedEvent;

@Component
public class InventoryIntegrationEventPublisher {
  private static final Logger log =
      LoggerFactory.getLogger(InventoryIntegrationEventPublisher.class);

  private final OutboxRepository outboxRepository;
  private final ObjectMapper objectMapper;
  private final String reservationCompletedTopic;

  public InventoryIntegrationEventPublisher(
      OutboxRepository outboxRepository,
      ObjectMapper objectMapper,
      @Value("${saga.topics.inventory-reservation-completed:inventory.reservation.completed}")
          String reservationCompletedTopic) {
    this.outboxRepository = outboxRepository;
    this.objectMapper = objectMapper;
    this.reservationCompletedTopic = reservationCompletedTopic;
  }

  public Mono<Void> publishReservationCompleted(
      Long orderId,
      UUID sagaId,
      boolean success,
      String reason,
      List<InventoryReservationCompletedEvent.Item> items) {
    InventoryReservationCompletedEvent event = buildEvent(orderId, sagaId, success, reason, items);
    String aggregateId = orderId != null ? orderId.toString() : sagaId.toString();
    return enqueueEvent(aggregateId, reservationCompletedTopic, event)
        .doOnSuccess(
            unused ->
                log.info(
                    "Enqueued InventoryReservationCompletedEvent sagaId={} orderId={} success={}",
                    sagaId,
                    orderId,
                    success))
        .doOnError(
            ex ->
                log.error(
                    "Failed to enqueue InventoryReservationCompletedEvent sagaId={} orderId={} success={}",
                    sagaId,
                    orderId,
                    success,
                    ex));
  }

  private InventoryReservationCompletedEvent buildEvent(
      Long orderId,
      UUID sagaId,
      boolean success,
      String reason,
      List<InventoryReservationCompletedEvent.Item> items) {
    return new InventoryReservationCompletedEvent(
        sagaId, orderId, success, reason, items, Instant.now());
  }

  private Mono<Void> enqueueEvent(String aggregateId, String topic, Object event) {
    return serialize(event)
        .flatMap(payload -> outboxRepository.save(pendingOutbox(aggregateId, topic, payload)))
        .then();
  }

  private Mono<String> serialize(Object event) {
    return Mono.fromCallable(() -> objectMapper.writeValueAsString(event))
        .onErrorMap(
            throwable ->
                new IllegalStateException("Failed to serialize inventory integration event", throwable));
  }

  private Outbox pendingOutbox(String aggregateId, String topic, String payload) {
    Outbox outbox = new Outbox();
    outbox.setAggregateId(aggregateId);
    outbox.setTopic(topic);
    outbox.setPayload(payload);
    outbox.setSent(false);
    outbox.setRetries(0);
    outbox.setCreatedAt(Instant.now());
    return outbox;
  }
}
