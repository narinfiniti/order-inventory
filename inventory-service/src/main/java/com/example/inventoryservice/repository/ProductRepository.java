package com.example.inventoryservice.repository;

import com.example.inventoryservice.model.Product;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.Modifying;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ProductRepository extends ReactiveCrudRepository<Product, Long> {
  @Query("SELECT * FROM products WHERE current_stock <= low_stock_threshold")
  Flux<Product> findByCurrentStockLessThanEqualToLowStockThreshold();

  /**
   * Atomically deduct stock if enough inventory exists. Returns number of rows
   * updated (0 if insufficient stock, 1 if success).
   */
  @Modifying
  @Query(
      "UPDATE products SET current_stock = current_stock - :quantity WHERE id = :id AND current_stock >= :quantity")
  Mono<Integer> deductStockIfAvailable(Long id, Integer quantity);
}
