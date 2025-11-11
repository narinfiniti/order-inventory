package com.example.orderservice.usecase;

import com.example.orderservice.mapper.OrderserviceMapper;
import com.example.orderservice.model.Order;
import com.example.orderservice.model.OrderItem;
import com.example.orderservice.repository.OrderItemRepository;
import com.example.orderservice.repository.OrderRepository;
import com.example.orderservice.repository.OutboxRepository;
import com.example.orderservice.service.OrderIntegrationEventPublisher;
import java.math.BigDecimal;
import java.util.List;
import com.example.orderservice.model.Outbox;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

public class CreateOrderUseCaseTest {

  private OrderRepository orderRepository;
  private OrderItemRepository orderItemRepository;
  private OutboxRepository outboxRepository;
  private OrderIntegrationEventPublisher eventPublisher;
  private CreateOrderUseCase createOrderUseCase;
  private OrderserviceMapper orderserviceMapper;

  @BeforeEach
  void setup() {
    orderRepository = Mockito.mock(OrderRepository.class);
    orderItemRepository = Mockito.mock(OrderItemRepository.class);
    outboxRepository = Mockito.mock(OutboxRepository.class);
    orderserviceMapper = Mockito.mock(OrderserviceMapper.class);
    ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
    eventPublisher = new OrderIntegrationEventPublisher(
            outboxRepository,
            objectMapper,
            "order.created",
            "saga.completed",
            orderserviceMapper);
    createOrderUseCase =
        new CreateOrderUseCase(orderRepository, orderItemRepository, eventPublisher);
  }

  @Test
  void createOrder_savesOrderAndItems() {
    Order order = new Order();
    OrderItem item = new OrderItem();
    item.setProductId(1L);
    item.setQuantity(2);
    item.setUnitPrice(new BigDecimal("5.00"));
    order.setItems(List.of(item));
    order.setCustomerEmail("customer@example.com");

    Order savedOrder = new Order();
    savedOrder.setId(100L);

    Mockito.when(orderRepository.save(Mockito.any(Order.class))).thenReturn(Mono.just(savedOrder));

    Mockito.when(orderItemRepository.save(Mockito.any(OrderItem.class)))
        .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

    Mockito.when(outboxRepository.save(Mockito.any(Outbox.class)))
        .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

    StepVerifier.create(createOrderUseCase.execute(new CreateOrderUseCase.Input(order, null)))
        .expectNextMatches(
            o ->
                o.getId() != null
                    && o.getItems().size() == 1
                    && o.getItems().get(0).getOrderId().equals(100L))
        .verifyComplete();
  }
}
