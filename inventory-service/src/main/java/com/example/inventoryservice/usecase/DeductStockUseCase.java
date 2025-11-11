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
import com.example.inventoryservice.config.InventoryProperties;

@Component
@Scope(value = WebApplicationContext.SCOPE_REQUEST, proxyMode = ScopedProxyMode.TARGET_CLASS)
public class DeductStockUseCase implements UseCase<DeductStockUseCase.Input, Mono<Product>> {
  private static final Logger logger = LoggerFactory.getLogger(DeductStockUseCase.class);

  public static class Input {
    public final Long productId;
    public final Integer quantity;

    public Input(Long productId, Integer quantity) {
      this.productId = productId;
      this.quantity = quantity;
    }
  }

  private final ProductRepository productRepository;
  private final InventoryProperties inventoryProperties;

  public DeductStockUseCase(ProductRepository productRepository, InventoryProperties inventoryProperties) {
    this.productRepository = productRepository;
    this.inventoryProperties = inventoryProperties;
  }

  @Override
  @Transactional // control transaction boundaries
  public Mono<Product> execute(Input in) {
    // Atomic conditional update avoids lost updates under concurrency.
    return productRepository
        .deductStockIfAvailable(in.productId, in.quantity)
        .flatMap(
            rows -> {
              if (rows == null || rows == 0) {
                return Mono.error(new IllegalStateException("Insufficient stock for product id: " + in.productId));
              }
              // Reload product to get current stock and threshold for logging
              return productRepository
                  .findById(in.productId)
                  .flatMap(
                      reloaded -> {
                        Integer effectiveThreshold = reloaded.getLowStockThreshold() != null
                            ? reloaded.getLowStockThreshold()
                            : inventoryProperties.getLowStockThreshold();
                        if (reloaded.getCurrentStock() <= effectiveThreshold) {
                          logger.warn(
                              "Product {} (ID: {}) is running low on stock after deduction. Current stock: {}, Threshold (effective): {}",
                              reloaded.getName(),
                              reloaded.getId(),
                              reloaded.getCurrentStock(),
                              effectiveThreshold);
                        }
                        return Mono.just(reloaded);
                      });
            });
  }
}
