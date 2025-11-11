package com.example.inventoryservice.service;

import com.example.shared.events.order.OrderCreatedEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderCreatedEventListener {
  private static final Logger log = LoggerFactory.getLogger(OrderCreatedEventListener.class);

  private final ObjectMapper objectMapper;
  private final InventorySagaService inventorySagaService;

  public OrderCreatedEventListener(
      ObjectMapper objectMapper,
      InventorySagaService inventorySagaService) {
    this.objectMapper = objectMapper;
    this.inventorySagaService = inventorySagaService;
  }

  @KafkaListener(topics = "${saga.topics.order-created:order.created}")
  public void onOrderCreated(String payload) {
    OrderCreatedEvent event = deserialize(payload);
    if (event == null) {
      return;
    }

    inventorySagaService
        .handleOrderCreated(event)
        .doOnError(
            ex ->
                log.error(
                    "Inventory saga handling failed for orderId={} sagaId={}",
                    event.orderId(),
                    event.sagaId(),
                    ex))
        .subscribe();
  }

  private OrderCreatedEvent deserialize(String payload) {
    try {
      return objectMapper.readValue(payload, OrderCreatedEvent.class);
    } catch (JsonProcessingException ex) {
      log.error("Failed to deserialize OrderCreatedEvent", ex);
      return null;
    }
  }
}
