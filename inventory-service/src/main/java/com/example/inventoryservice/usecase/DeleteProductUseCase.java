package com.example.inventoryservice.usecase;

import com.example.inventoryservice.repository.ProductRepository;
import com.example.shared.usecase.UseCase;

import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Component
@Scope(value = WebApplicationContext.SCOPE_REQUEST, proxyMode = ScopedProxyMode.TARGET_CLASS)
public class DeleteProductUseCase implements UseCase<Long, Mono<Void>> {

  private final ProductRepository productRepository;

  public DeleteProductUseCase(ProductRepository productRepository) {
    this.productRepository = productRepository;
  }

  @Override
  @Transactional // control transaction boundaries
  public Mono<Void> execute(Long id) {
    return productRepository.deleteById(id);
  }
}
