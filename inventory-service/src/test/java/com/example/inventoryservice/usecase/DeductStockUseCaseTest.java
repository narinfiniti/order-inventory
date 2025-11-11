package com.example.inventoryservice.usecase;

import com.example.inventoryservice.model.Product;
import com.example.inventoryservice.config.InventoryProperties;
import com.example.inventoryservice.repository.ProductRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

public class DeductStockUseCaseTest {
  private ProductRepository productRepository;
  private DeductStockUseCase deductStockUseCase;

  @BeforeEach
  void setup() {
    productRepository = Mockito.mock(ProductRepository.class);
    InventoryProperties props = new InventoryProperties();
    props.setLowStockThreshold(10);
    deductStockUseCase = new DeductStockUseCase(productRepository, props);
  }

  @Test
  void deductStock_success() {
    Product p = new Product();
    p.setId(1L);
    p.setName("Test");
    p.setCurrentStock(10);
    p.setLowStockThreshold(2);
    p.setPrice(new BigDecimal("3.00"));

  Product after = new Product();
  after.setId(1L);
  after.setName("Test");
  after.setCurrentStock(7);
  after.setLowStockThreshold(2);
  after.setPrice(new BigDecimal("3.00"));

  Mockito.when(productRepository.deductStockIfAvailable(1L, 3)).thenReturn(Mono.just(1));
  Mockito.when(productRepository.findById(1L)).thenReturn(Mono.just(after));

    StepVerifier.create(deductStockUseCase.execute(new DeductStockUseCase.Input(1L, 3)))
        .expectNextMatches(prod -> prod.getCurrentStock() == 7)
        .verifyComplete();
  }

  @Test
  void deductStock_insufficient() {
    Mockito.when(productRepository.deductStockIfAvailable(1L, 5)).thenReturn(Mono.just(0));

    StepVerifier.create(deductStockUseCase.execute(new DeductStockUseCase.Input(1L, 5)))
        .expectErrorSatisfies(
            err -> {
              assert err instanceof IllegalStateException;
            })
        .verify();
  }
}
