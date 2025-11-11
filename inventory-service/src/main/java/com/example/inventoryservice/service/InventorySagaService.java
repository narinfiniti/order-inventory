package com.example.inventoryservice.service;

import com.example.inventoryservice.repository.ProductRepository;
import com.example.shared.events.inventory.InventoryReservationCompletedEvent;
import com.example.shared.events.order.OrderCreatedEvent;
import com.example.shared.services.OutboxTransactionalService;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class InventorySagaService {
  private static final Logger log = LoggerFactory.getLogger(InventorySagaService.class);

  private final ProductRepository productRepository;
  private final InventoryIntegrationEventPublisher eventPublisher;
  private final OutboxTransactionalService outboxTransactionalService;

  public InventorySagaService(
      ProductRepository productRepository,
      InventoryIntegrationEventPublisher eventPublisher,
      OutboxTransactionalService outboxTransactionalService) {
    this.productRepository = productRepository;
    this.eventPublisher = eventPublisher;
    this.outboxTransactionalService = outboxTransactionalService;
  }

  public Mono<Void> handleOrderCreated(OrderCreatedEvent event) {
    return outboxTransactionalService
        .saveWithOutbox(
            reserveStock(event),
            items ->
                eventPublisher.publishReservationCompleted(
                    event.orderId(), event.sagaId(), true, null, items))
        .then()
        .doOnSuccess(
            unused ->
                log.info(
                    "Reserved inventory for orderId={} sagaId={} items={}",
                    event.orderId(),
                    event.sagaId(),
                    event.items().size()))
        .onErrorResume(ex -> handleReservationFailure(event, ex));
  }

  private Mono<List<InventoryReservationCompletedEvent.Item>> reserveStock(OrderCreatedEvent event) {
    return Flux.fromIterable(event.items())
        .concatMap(orderItem ->
            productRepository
                .findById(orderItem.productId())
                .switchIfEmpty(
                    Mono.error(
                        new IllegalStateException(
                            "Product not found: " + orderItem.productId())))
                .flatMap(product -> {
                  if (product.getCurrentStock() < orderItem.quantity()) {
                    return Mono.error(
                        new IllegalStateException(
                            "Insufficient stock for product " + orderItem.productId()));
                  }
                  product.setCurrentStock(product.getCurrentStock() - orderItem.quantity());
                  return productRepository
                      .save(product)
                      .map(
                          saved ->
                              new InventoryReservationCompletedEvent.Item(
                                  saved.getId(), orderItem.quantity(), saved.getCurrentStock()));
                }))
        .collectList();
  }

  private Mono<Void> handleReservationFailure(OrderCreatedEvent event, Throwable error) {
    log.warn(
        "Inventory reservation failed for orderId={} sagaId={}, reason={}",
        event.orderId(),
        event.sagaId(),
        error.getMessage());

    List<InventoryReservationCompletedEvent.Item> failureItems =
        event.items().stream()
            .map(item -> new InventoryReservationCompletedEvent.Item(item.productId(), item.quantity(), null))
            .collect(Collectors.toList());

    return eventPublisher
        .publishReservationCompleted(
            event.orderId(), event.sagaId(), false, error.getMessage(), failureItems)
        .then();
  }
}
