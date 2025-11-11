package com.example.orderservice.usecase;

import com.example.orderservice.model.Order;
import com.example.orderservice.model.OrderItem;
import com.example.orderservice.repository.OrderItemRepository;
import com.example.orderservice.repository.OrderRepository;
import com.example.orderservice.service.OrderIntegrationEventPublisher;
import com.example.shared.usecase.UseCase;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.transaction.annotation.Transactional;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
@Scope(value = WebApplicationContext.SCOPE_REQUEST, proxyMode = ScopedProxyMode.TARGET_CLASS)
public class CreateOrderUseCase implements UseCase<CreateOrderUseCase.Input, Mono<Order>> {
  private final OrderRepository orderRepository;
  private final OrderItemRepository orderItemRepository;
  private final OrderIntegrationEventPublisher eventPublisher;

  public CreateOrderUseCase(
      OrderRepository orderRepository,
      OrderItemRepository orderItemRepository,
      OrderIntegrationEventPublisher eventPublisher) {
    this.orderRepository = orderRepository;
    this.orderItemRepository = orderItemRepository;
    this.eventPublisher = eventPublisher;
  }

  public record Input(Order order, UUID sagaId) {}

  @Override
  @Transactional // control transaction boundaries
  public Mono<Order> execute(Input input) {
    Order order = input.order();
    UUID sagaId = input.sagaId();
    // NOTE: inventory checks/deductions are performed by the BFF orchestrator.
    order.setTotalAmount(
        order.getItems().stream()
            .map(i -> i.getUnitPrice().multiply(new BigDecimal(i.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add));
    order.setStatus("PENDING");
    order.onCreate(Instant.now());
    return orderRepository
        .save(order)
        .flatMap(
            savedOrder -> {
              List<OrderItem> items = order.getItems();
              if (items == null || items.isEmpty()) {
                return Mono.just(savedOrder);
              }

              return Flux.fromIterable(items)
                  .flatMap(
                      item -> {
                        // set foreign key to link the item to saved order
                        item.setOrderId(savedOrder.getId());
                        if (item.getSubtotal() == null) {
                          item.setSubtotal(
                              item.getUnitPrice()
                                  .multiply(new BigDecimal(item.getQuantity())));
                        }
                        return orderItemRepository.save(item);
                      })
                  .collectList()
                  .map(
                      savedItems -> {
                        savedOrder.setItems(savedItems);
                        return savedOrder;
                      });
            })
        .flatMap(
            savedOrder ->
                eventPublisher
                    .publishOrderCreated(savedOrder, sagaId)
                    .thenReturn(savedOrder));
  }
}
