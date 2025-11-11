package com.example.orderservice.client;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
public class InventoryClient {

  @Autowired private WebClient inventoryWebClient;

  public Mono<Boolean> checkAndDeductStock(Long productId, Integer quantity) {
    return inventoryWebClient
        .post()
        .uri("/api/inventory/products/{id}/deduct?quantity={quantity}", productId, quantity)
        .retrieve()
        .bodyToMono(ProductResponse.class)
        .map(response -> true)
        .onErrorReturn(false);
  }

  private static record ProductResponse(Long id, String name, Integer currentStock) {}
}
