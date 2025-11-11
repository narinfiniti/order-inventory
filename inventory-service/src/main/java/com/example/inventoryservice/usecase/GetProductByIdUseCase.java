package com.example.inventoryservice.usecase;

import com.example.inventoryservice.model.Product;
import com.example.inventoryservice.repository.ProductRepository;
import com.example.shared.usecase.UseCase;

import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.web.context.WebApplicationContext;
import reactor.core.publisher.Mono;

@Component
@Scope(value = WebApplicationContext.SCOPE_REQUEST, proxyMode = ScopedProxyMode.TARGET_CLASS)
public class GetProductByIdUseCase implements UseCase<Long, Mono<Product>> {

  private final ProductRepository productRepository;

  public GetProductByIdUseCase(ProductRepository productRepository) {
    this.productRepository = productRepository;
  }

  @Override
  public Mono<Product> execute(Long id) {
    return productRepository.findById(id);
  }
}
