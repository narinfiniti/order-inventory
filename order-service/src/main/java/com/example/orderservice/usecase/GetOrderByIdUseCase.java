package com.example.orderservice.usecase;

import com.example.orderservice.model.Order;
import com.example.orderservice.repository.OrderRepository;
import com.example.shared.usecase.UseCase;

import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.web.context.WebApplicationContext;
import reactor.core.publisher.Mono;

@Component
@Scope(value = WebApplicationContext.SCOPE_REQUEST, proxyMode = ScopedProxyMode.TARGET_CLASS)
public class GetOrderByIdUseCase implements UseCase<Long, Mono<Order>> {

  private final OrderRepository orderRepository;

  public GetOrderByIdUseCase(OrderRepository orderRepository) {
    this.orderRepository = orderRepository;
  }

  @Override
  public Mono<Order> execute(Long id) {
    return orderRepository.findById(id);
  }
}
