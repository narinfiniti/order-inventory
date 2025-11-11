package com.example.orderservice.eventsAndHandlers;

import com.example.orderservice.repository.OrderRepository;
import com.example.orderservice.service.OrderIntegrationEventPublisher;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import com.example.shared.events.inventory.InventoryReservationCompletedEvent;

@Component
public class InventoryReservationCompletedEventHandler {

  private static final Logger log =
      LoggerFactory.getLogger(InventoryReservationCompletedEventHandler.class);

  private final OrderRepository orderRepository;
  private final OrderIntegrationEventPublisher eventPublisher;

  public InventoryReservationCompletedEventHandler(
      OrderRepository orderRepository,
      OrderIntegrationEventPublisher eventPublisher) {
    this.orderRepository = orderRepository;
    this.eventPublisher = eventPublisher;
  }

  public Mono<Void> handle(InventoryReservationCompletedEvent event) {
    return orderRepository
        .findById(event.orderId())
                .switchIfEmpty(
                        Mono.defer(
                                () -> {
                                    log.warn(
                                            "Received inventory reservation event for missing orderId={}",
                                            event.orderId());
                                    return Mono.empty();
                                }))
        .flatMap(
            order -> {
              String status = event.success() ? "COMPLETED" : "FAILED";
              order.setStatus(status);
                            order.onUpdate(Instant.now());
              return orderRepository
                  .save(order)
                  .flatMap(
                      saved ->
                          eventPublisher.publishSagaCompleted(
                              event.sagaId(), saved, event.success(), event.reason()))
                  .doOnSuccess(
                      unused ->
                          log.info(
                              "Order {} status updated to {} based on inventory reservation result",
                              order.getId(),
                              status));
            })
        .then();
  }
}