package com.example.orderservice.usecase;

import com.example.orderservice.model.Order;
import com.example.orderservice.repository.OrderRepository;
import com.example.shared.usecase.UseCase;

import java.time.Instant;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@Scope(value = WebApplicationContext.SCOPE_REQUEST, proxyMode = ScopedProxyMode.TARGET_CLASS)
public class UpdateOrderStatusUseCase
    implements UseCase<UpdateOrderStatusUseCase.Input, Mono<Order>> {

  public static class Input {
    public final Long id;
    public final String status;

    public Input(Long id, String status) {
      this.id = id;
      this.status = status;
    }
  }

  private final OrderRepository orderRepository;

  public UpdateOrderStatusUseCase(OrderRepository orderRepository) {
    this.orderRepository = orderRepository;
  }

  @Override
  @Transactional // control transaction boundaries
  public Mono<Order> execute(Input in) {
    return orderRepository
        .findById(in.id)
        .flatMap(
            existing -> {
              existing.setStatus(in.status);
              existing.onUpdate(Instant.now());
              return orderRepository.save(existing);
            });
  }
}