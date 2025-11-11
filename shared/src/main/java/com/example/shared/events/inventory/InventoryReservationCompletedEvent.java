package com.example.shared.events.inventory;

import com.example.shared.events.IntegrationEvent;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record InventoryReservationCompletedEvent(
    UUID sagaId,
    Long orderId,
    boolean success,
    String reason,
    List<Item> items,
    Instant occurredAt) implements IntegrationEvent {

  public static final String TYPE = "inventory.reservation.completed";

  public InventoryReservationCompletedEvent {
    if (items == null) {
      items = List.of();
    } else {
      items = List.copyOf(items);
    }
    if (occurredAt == null) {
      occurredAt = Instant.now();
    }
    if (!success && (reason == null || reason.isBlank())) {
      reason = "Unknown failure";
    }
  }

  @Override
  public String type() {
    return TYPE;
  }

  public record Item(Long productId, Integer requestedQuantity, Integer remainingStock) {}
}
