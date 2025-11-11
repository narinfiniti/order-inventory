package com.example.bfforchestrator.services;

import com.example.bfforchestrator.mapper.OrchestratorMapper;
import com.example.bfforchestrator.model.Saga;
import com.example.bfforchestrator.repository.SagaRepository;
import com.example.shared.events.SagaCompletedEvent;
import com.example.shared.events.inventory.InventoryReservationCompletedEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class SagaEventListener {
  private static final Logger log = LoggerFactory.getLogger(SagaEventListener.class);

  private final SagaRepository sagaRepository;
  private final ObjectMapper objectMapper;
  private final SagaUpdatePublisher sagaUpdatePublisher;
  private final OrchestratorMapper orchestratorMapper;

  public SagaEventListener(
      SagaRepository sagaRepository,
      ObjectMapper objectMapper,
      SagaUpdatePublisher sagaUpdatePublisher,
      OrchestratorMapper orchestratorMapper) {
    this.sagaRepository = sagaRepository;
    this.objectMapper = objectMapper;
    this.sagaUpdatePublisher = sagaUpdatePublisher;
    this.orchestratorMapper = orchestratorMapper;
  }

  @KafkaListener(topics = "${saga.topics.inventory-reservation-completed:inventory.reservation.completed}")
  public void onInventoryReservationEvent(String payload) {
    InventoryReservationCompletedEvent event =
        readEvent(payload, InventoryReservationCompletedEvent.class);
    if (event == null || event.sagaId() == null) {
      return;
    }

    UUID sagaId = event.sagaId();
    sagaRepository
        .findById(sagaId)
        .flatMap(saga -> applyInventoryEvent(saga, event))
        .doOnError(
            ex ->
                log.error(
                    "Failed to update saga {} from inventory reservation event", sagaId, ex))
        .subscribe();
  }

  @KafkaListener(topics = "${saga.topics.saga-completed:saga.completed}")
  public void onSagaCompletedEvent(String payload) {
    SagaCompletedEvent event = readEvent(payload, SagaCompletedEvent.class);
    if (event == null || event.sagaId() == null) {
      return;
    }

    UUID sagaId = event.sagaId();
    sagaRepository
        .findById(sagaId)
        .flatMap(saga -> markSagaCompletedEvent(saga, event))
        .doOnError(
            ex -> log.error("Failed to update saga {} from completion event", sagaId, ex))
        .subscribe();
  }

  private Mono<Saga> applyInventoryEvent(
      Saga saga, InventoryReservationCompletedEvent event) {
    saga.setUpdatedAt(Instant.now());
    saga.setPayload(serializeSafely(event, saga.getPayload()));
    saga.setState(event.success() ? "AWAITING_COMPLETION" : "FAILED");
    return sagaRepository
        .save(saga)
        .doOnSuccess(saved -> sagaUpdatePublisher.emit(orchestratorMapper.map(saved)));
  }

  private Mono<Saga> markSagaCompletedEvent(Saga saga, SagaCompletedEvent event) {
    saga.setUpdatedAt(Instant.now());
    saga.setPayload(serializeSafely(event, saga.getPayload()));
    saga.setState(event.finalStatus());
    return sagaRepository
        .save(saga)
        .doOnSuccess(saved -> sagaUpdatePublisher.emit(orchestratorMapper.map(saved)));
  }

  private <T> T readEvent(String payload, Class<T> type) {
    try {
      return objectMapper.readValue(payload, type);
    } catch (JsonProcessingException ex) {
      log.error("Failed to deserialize {} payload", type.getSimpleName(), ex);
      return null;
    }
  }
    private String serializeSafely(Object value, String fallback) {
    try {
      return objectMapper.writeValueAsString(value);
    } catch (JsonProcessingException e) {
      log.warn("Failed to serialize saga payload, keeping fallback", e);
      return fallback;
    }
  }
}
