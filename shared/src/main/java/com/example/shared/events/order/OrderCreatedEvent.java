package com.example.shared.events.order;

import com.example.shared.events.IntegrationEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderCreatedEvent(
    UUID sagaId,
    Long orderId,
    String status,
    String customerEmail,
    BigDecimal totalAmount,
    List<Item> items,
    Instant occurredAt) implements IntegrationEvent {

  public static final String TYPE = "order.created";

  public OrderCreatedEvent {
    if (items == null) {
      items = List.of();
    } else {
      items = List.copyOf(items);
    }
    if (occurredAt == null) {
      occurredAt = Instant.now();
    }
  }

  @Override
  public String type() {
    return TYPE;
  }

  public record Item(
      Long productId,
      String productName,
      Integer quantity,
      BigDecimal unitPrice,
      BigDecimal subtotal) {}
}
