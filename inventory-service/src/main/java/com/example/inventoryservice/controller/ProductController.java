package com.example.inventoryservice.controller;

import com.example.inventoryservice.model.Product;
// ProductService exists in the codebase but controllers call use-cases directly now.
import com.example.inventoryservice.usecase.CreateProductUseCase;
import com.example.inventoryservice.usecase.DeductStockUseCase;
import com.example.inventoryservice.usecase.DeleteProductUseCase;
import com.example.inventoryservice.usecase.GetAllProductsUseCase;
import com.example.inventoryservice.usecase.GetLowStockProductsUseCase;
import com.example.inventoryservice.usecase.GetProductByIdUseCase;
import com.example.inventoryservice.usecase.AddStockUseCase;
import com.example.inventoryservice.usecase.UpdateProductUseCase;
import com.example.inventoryservice.usecase.UseCaseDispatcher;
// constructor injection used; no field @Autowired required
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.annotation.RequestScope;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RequestScope
@RestController
@RequestMapping("/api/inventory")
public class ProductController {

  // ProductService retained in codebase; controllers now use use-cases directly

  private final UseCaseDispatcher useCaseDispatcher;

  public ProductController(UseCaseDispatcher useCaseDispatcher) {
    this.useCaseDispatcher = useCaseDispatcher;
  }

  @GetMapping("/products")
  public Flux<Product> getAllProducts() {
    return useCaseDispatcher.dispatch(GetAllProductsUseCase.class, null);
  }

  @GetMapping("/products/{id}")
  public Mono<ResponseEntity<Product>> getProductById(@PathVariable Long id) {
    return useCaseDispatcher
        .dispatch(GetProductByIdUseCase.class, id)
        .map(ResponseEntity::ok)
        .defaultIfEmpty(ResponseEntity.notFound().build());
  }

  @PostMapping("/products")
  public Mono<ResponseEntity<Product>> createProduct(@RequestBody Product product) {
    return useCaseDispatcher.dispatch(CreateProductUseCase.class, product).map(ResponseEntity::ok);
  }

  @PutMapping("/products/{id}")
  public Mono<ResponseEntity<Product>> updateProduct(
      @PathVariable Long id, @RequestBody Product product) {
    return useCaseDispatcher
        .dispatch(UpdateProductUseCase.class, new UpdateProductUseCase.Input(id, product))
        .map(ResponseEntity::ok)
        .defaultIfEmpty(ResponseEntity.notFound().build());
  }

  @PostMapping("/products/{id}/deduct")
  public Mono<ResponseEntity<Product>> deductStock(
      @PathVariable Long id, @RequestParam Integer quantity) {
    return useCaseDispatcher
        .dispatch(DeductStockUseCase.class, new DeductStockUseCase.Input(id, quantity))
        .map(ResponseEntity::ok)
        .onErrorResume(
            IllegalStateException.class, e -> Mono.just(ResponseEntity.badRequest().build()))
        .defaultIfEmpty(ResponseEntity.notFound().build());
  }

  @PostMapping("/products/{id}/add")
  public Mono<ResponseEntity<Product>> addStock(
      @PathVariable Long id, @RequestParam Integer quantity) {
    return useCaseDispatcher
        .dispatch(AddStockUseCase.class, new AddStockUseCase.Input(id, quantity))
        .map(ResponseEntity::ok)
        .defaultIfEmpty(ResponseEntity.notFound().build());
  }

  @DeleteMapping("/products/{id}")
  public Mono<ResponseEntity<Void>> deleteProduct(@PathVariable Long id) {
    return useCaseDispatcher
        .dispatch(DeleteProductUseCase.class, id)
        .thenReturn(ResponseEntity.ok().<Void>build());
  }

  @GetMapping("/products/low-stock")
  public Flux<Product> getLowStockProducts() {
    return useCaseDispatcher.dispatch(GetLowStockProductsUseCase.class, null);
  }
}
