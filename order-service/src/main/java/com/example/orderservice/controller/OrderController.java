package com.example.orderservice.controller;

import com.example.orderservice.model.Order;
// OrderService exists for compatibility; controllers invoke use-cases instead.
import com.example.orderservice.usecase.CreateOrderUseCase;
import com.example.orderservice.usecase.DeleteOrderUseCase;
import com.example.orderservice.usecase.GetAllOrdersUseCase;
import com.example.orderservice.usecase.GetOrderByIdUseCase;
import com.example.orderservice.usecase.UpdateOrderStatusUseCase;
import com.example.orderservice.usecase.UseCaseDispatcher;
// constructor injection used; no field @Autowired required
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.annotation.RequestScope;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RequestScope
@RestController
@RequestMapping("/api/orders")
public class OrderController {

  // OrderService retained in codebase; controllers now use use-cases directly

  private final UseCaseDispatcher useCaseDispatcher;

  public OrderController(UseCaseDispatcher useCaseDispatcher) {
    this.useCaseDispatcher = useCaseDispatcher;
  }

  @GetMapping
  public Flux<Order> getAllOrders() {
    return useCaseDispatcher.dispatch(GetAllOrdersUseCase.class, null);
  }

  @GetMapping("/{id}")
  public Mono<ResponseEntity<Order>> getOrderById(@PathVariable Long id) {
    return useCaseDispatcher
        .dispatch(GetOrderByIdUseCase.class, id)
        .map(ResponseEntity::ok)
        .defaultIfEmpty(ResponseEntity.notFound().build());
  }

  @PostMapping
  public Mono<ResponseEntity<Order>> createOrder(
      @RequestBody Order order,
      @RequestHeader(value = "X-Saga-Id", required = false) UUID sagaId) {
    return useCaseDispatcher
        .dispatch(CreateOrderUseCase.class, new CreateOrderUseCase.Input(order, sagaId))
        .map(ResponseEntity::ok);
  }

  @PutMapping("/{id}/status")
  public Mono<ResponseEntity<Order>> updateOrderStatus(
      @PathVariable Long id, @RequestParam String status) {
    return useCaseDispatcher
        .dispatch(UpdateOrderStatusUseCase.class, new UpdateOrderStatusUseCase.Input(id, status))
        .map(ResponseEntity::ok)
        .defaultIfEmpty(ResponseEntity.notFound().build());
  }

  @DeleteMapping("/{id}")
  public Mono<ResponseEntity<Void>> deleteOrder(@PathVariable Long id) {
    return useCaseDispatcher
        .dispatch(DeleteOrderUseCase.class, id)
        .thenReturn(ResponseEntity.ok().<Void>build());
  }
}
