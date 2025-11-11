package com.example.inventoryservice.usecase;

import com.example.inventoryservice.model.Product;
import com.example.inventoryservice.repository.ProductRepository;
import com.example.shared.usecase.UseCase;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Component
@Scope(value = WebApplicationContext.SCOPE_REQUEST, proxyMode = ScopedProxyMode.TARGET_CLASS)
public class CreateProductUseCase implements UseCase<Product, Mono<Product>> {
  private static final Logger logger = LoggerFactory.getLogger(CreateProductUseCase.class);

  private final ProductRepository productRepository;

  public CreateProductUseCase(ProductRepository productRepository) {
    this.productRepository = productRepository;
  }

  @Override
  @Transactional // control transaction boundaries
  public Mono<Product> execute(Product product) {
    return productRepository
        .save(product)
        .doOnSuccess(p -> logger.info("Created product: {} (id={})", p.getName(), p.getId()));
  }
}
