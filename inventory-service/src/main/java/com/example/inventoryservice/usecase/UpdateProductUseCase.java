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
public class UpdateProductUseCase implements UseCase<UpdateProductUseCase.Input, Mono<Product>> {
  private static final Logger logger = LoggerFactory.getLogger(UpdateProductUseCase.class);

  public static class Input {
    public final Long id;
    public final Product product;

    public Input(Long id, Product product) {
      this.id = id;
      this.product = product;
    }
  }

  private final ProductRepository productRepository;

  public UpdateProductUseCase(ProductRepository productRepository) {
    this.productRepository = productRepository;
  }

  @Override
  @Transactional // control transaction boundaries
  public Mono<Product> execute(Input in) {
    return productRepository
        .findById(in.id)
        .flatMap(
            existing -> {
              existing.setName(in.product.getName());
              existing.setDescription(in.product.getDescription());
              existing.setPrice(in.product.getPrice());
              existing.setCurrentStock(in.product.getCurrentStock());
              existing.setLowStockThreshold(in.product.getLowStockThreshold());

              return productRepository
                  .save(existing)
                  .doOnSuccess(
                      updated -> {
                        if (updated.isLowStock()) {
                          logger.warn(
                              "Product {} (ID: {}) is running low on stock. Current stock: {}, Threshold: {}",
                              updated.getName(),
                              updated.getId(),
                              updated.getCurrentStock(),
                              updated.getLowStockThreshold());
                        }
                      });
            });
  }
}
