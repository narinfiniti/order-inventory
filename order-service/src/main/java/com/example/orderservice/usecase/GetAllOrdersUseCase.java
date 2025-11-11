package com.example.orderservice.usecase;

import com.example.orderservice.model.Order;
import com.example.orderservice.repository.OrderRepository;
import com.example.shared.usecase.UseCase;

import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.web.context.WebApplicationContext;
import reactor.core.publisher.Flux;

@Component
@Scope(value = WebApplicationContext.SCOPE_REQUEST, proxyMode = ScopedProxyMode.TARGET_CLASS)
public class GetAllOrdersUseCase implements UseCase<Void, Flux<Order>> {

  private final OrderRepository orderRepository;

  public GetAllOrdersUseCase(OrderRepository orderRepository) {
    this.orderRepository = orderRepository;
  }

  @Override
  public Flux<Order> execute(Void unused) {
    return orderRepository.findAll();
  }
}
