package com.example.inventoryservice.usecase;

import com.example.inventoryservice.model.Product;
import com.example.inventoryservice.repository.ProductRepository;
import com.example.shared.usecase.UseCase;

import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.web.context.WebApplicationContext;
import reactor.core.publisher.Flux;

@Component
@Scope(value = WebApplicationContext.SCOPE_REQUEST, proxyMode = ScopedProxyMode.TARGET_CLASS)
public class GetLowStockProductsUseCase implements UseCase<Void, Flux<Product>> {

  private final ProductRepository productRepository;

  public GetLowStockProductsUseCase(ProductRepository productRepository) {
    this.productRepository = productRepository;
  }

  @Override
  public Flux<Product> execute(Void unused) {
    return productRepository.findByCurrentStockLessThanEqualToLowStockThreshold();
  }
}
