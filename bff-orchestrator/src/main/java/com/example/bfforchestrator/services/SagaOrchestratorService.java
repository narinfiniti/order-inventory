package com.example.bfforchestrator.services;

import com.example.bfforchestrator.contracts.OrderDtoInput;
import com.example.bfforchestrator.contracts.OrderDtoResponse;
import com.example.bfforchestrator.contracts.SagaStatusDto;
import com.example.bfforchestrator.mapper.OrchestratorMapper;
import com.example.bfforchestrator.model.Saga;
import com.example.bfforchestrator.repository.SagaRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class SagaOrchestratorService {
  private static final Logger log = LoggerFactory.getLogger(SagaOrchestratorService.class);

  private final SagaRepository sagaRepository;
  private final ObjectMapper objectMapper;
  private final OrderCommandGateway orderCommandGateway;
  private final SagaUpdatePublisher sagaUpdatePublisher;
  private final OrchestratorMapper orchestratorMapper;

  public SagaOrchestratorService(
      SagaRepository sagaRepository,
      ObjectMapper objectMapper,
      OrchestratorMapper orchestratorMapper,
      OrderCommandGateway orderCommandGateway,
      SagaUpdatePublisher sagaUpdatePublisher) {
    this.sagaRepository = sagaRepository;
    this.objectMapper = objectMapper;
    this.orchestratorMapper = orchestratorMapper;
    this.orderCommandGateway = orderCommandGateway;
    this.sagaUpdatePublisher = sagaUpdatePublisher;
  }

  public Mono<UUID> startOrderSaga(OrderDtoInput input) {
    String payload = serializeSafely(input, "{}");
    Saga saga = Saga.create("ORDER_CREATION", payload);

    return sagaRepository
        .save(saga)
        .flatMap(
            savedSaga ->
                orderCommandGateway
                    .createOrder(input, savedSaga.getId())
                    .flatMap(order -> markSagaInProgress(savedSaga, order))
                    .thenReturn(savedSaga.getId())
                    .onErrorResume(ex -> markSagaFailed(savedSaga, ex)))
        .onErrorMap(ex -> new RuntimeException("Failed to start saga", ex));
  }

  private Mono<Saga> markSagaInProgress(Saga saga, OrderDtoResponse order) {
    saga.setState("IN_PROGRESS");
    saga.setUpdatedAt(Instant.now());
    saga.setPayload(serializeSafely(order, saga.getPayload()));

    return sagaRepository
        .save(saga)
        .doOnSuccess(updated -> sagaUpdatePublisher.emit(orchestratorMapper.map(updated)));
  }

  private Mono<UUID> markSagaFailed(Saga saga, Throwable error) {
    saga.setState("FAILED");
    saga.setUpdatedAt(Instant.now());
    saga.setPayload(
        serializeSafely(
            Map.of(
                "error", error.getMessage(),
                "originalPayload", saga.getPayload()),
            saga.getPayload()));

    return sagaRepository
        .save(saga)
        .doOnSuccess(updated -> sagaUpdatePublisher.emit(orchestratorMapper.map(updated)))
        .then(Mono.error(error));
  }

  public Mono<SagaStatusDto> getSagaStatus(UUID id) {
    return sagaRepository
        .findById(id)
        .map(orchestratorMapper::map);
  }

  public Flux<SagaStatusDto> streamSaga(UUID sagaId) {
    return getSagaStatus(sagaId)
        .flux()
        .concatWith(sagaUpdatePublisher.stream(sagaId));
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
