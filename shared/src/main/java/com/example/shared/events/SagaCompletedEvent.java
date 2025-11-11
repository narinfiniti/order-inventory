package com.example.shared.events;

import com.example.shared.events.IntegrationEvent;
import java.time.Instant;
import java.util.UUID;

public record SagaCompletedEvent(
    UUID sagaId,
    Long orderId,
    String finalStatus,
    String message,
    Instant occurredAt) implements IntegrationEvent {

  public static final String TYPE = "saga.completed";

  public SagaCompletedEvent {
    occurredAt = occurredAt == null ? Instant.now() : occurredAt;
  }

  @Override
  public String type() {
    return TYPE;
  }
}