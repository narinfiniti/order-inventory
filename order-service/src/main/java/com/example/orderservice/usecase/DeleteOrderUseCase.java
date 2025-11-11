package com.example.orderservice.usecase;

import com.example.orderservice.repository.OrderRepository;
import com.example.shared.usecase.UseCase;

import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Component
@Scope(value = WebApplicationContext.SCOPE_REQUEST, proxyMode = ScopedProxyMode.TARGET_CLASS)
public class DeleteOrderUseCase implements UseCase<Long, Mono<Void>> {

  private final OrderRepository orderRepository;

  public DeleteOrderUseCase(OrderRepository orderRepository) {
    this.orderRepository = orderRepository;
  }

  @Override
  @Transactional // control transaction boundaries
  public Mono<Void> execute(Long id) {
    return orderRepository.deleteById(id);
  }
}
