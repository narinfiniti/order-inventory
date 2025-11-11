package com.example.orderservice.service;

import com.example.orderservice.eventsAndHandlers.InventoryReservationCompletedEventHandler;
import com.example.shared.events.inventory.InventoryReservationCompletedEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class InventoryReservationEventListener {
  private static final Logger log = LoggerFactory.getLogger(InventoryReservationEventListener.class);

  private final ObjectMapper objectMapper;
  private final InventoryReservationCompletedEventHandler handler;

  public InventoryReservationEventListener(
      ObjectMapper objectMapper,
      InventoryReservationCompletedEventHandler handler) {
    this.objectMapper = objectMapper;
    this.handler = handler;
  }

  @KafkaListener(topics = "${saga.topics.inventory-reservation-completed:inventory.reservation.completed}")
  public void onInventoryReservationCompleted(String payload) {
    InventoryReservationCompletedEvent event = deserialize(payload);
    if (event == null) {
      return;
    }

    handler
        .handle(event)
        .doOnError(
            ex ->
                log.error(
                    "Failed to process inventory reservation event for orderId={} sagaId={}",
                    event.orderId(),
                    event.sagaId(),
                    ex))
        .subscribe();
  }

  private InventoryReservationCompletedEvent deserialize(String payload) {
    try {
      return objectMapper.readValue(payload, InventoryReservationCompletedEvent.class);
    } catch (JsonProcessingException ex) {
      log.error("Failed to deserialize InventoryReservationCompletedEvent", ex);
      return null;
    }
  }
}
