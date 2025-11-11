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
public class AddStockUseCase implements UseCase<AddStockUseCase.Input, Mono<Product>> {
  private static final Logger logger = LoggerFactory.getLogger(AddStockUseCase.class);

  public static class Input {
    public final Long productId;
    public final Integer quantity;

    public Input(Long productId, Integer quantity) {
      this.productId = productId;
      this.quantity = quantity;
    }
  }

  private final ProductRepository productRepository;

  public AddStockUseCase(ProductRepository productRepository) {
    this.productRepository = productRepository;
  }

  @Override
  @Transactional // control transaction boundaries
  public Mono<Product> execute(Input in) {
    return productRepository
        .findById(in.productId)
        .flatMap(
            product -> {
              product.setCurrentStock(product.getCurrentStock() + in.quantity);
              return productRepository
                  .save(product)
                  .doOnSuccess(
                      updated ->
                          logger.info(
                              "Added product {} (id={}) by {} units. New stock={}",
                              updated.getName(),
                              updated.getId(),
                              in.quantity,
                              updated.getCurrentStock()));
            });
  }
}
