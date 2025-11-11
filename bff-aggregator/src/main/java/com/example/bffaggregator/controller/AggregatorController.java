package com.example.bffaggregator.controller;

import com.example.bffaggregator.contracts.OrderAggregateDtoResponse;
import com.example.bffaggregator.contracts.OrderDto;
import com.example.bffaggregator.contracts.ProductDto;
import com.example.bffaggregator.mapper.AggregatorMapper;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
// Public endpoints are exposed only via the API Gateway. This controller aligns its paths
// with gateway routes (/api/orders/**, /api/inventory/**) by using /api as the base path.
@RequestMapping("/api")
public class AggregatorController {

  private final WebClient orderClient;
  private final WebClient inventoryClient;
  private final AggregatorMapper mapper;

  public AggregatorController(WebClient.Builder webClientBuilder, AggregatorMapper mapper) {
    this.orderClient = webClientBuilder.baseUrl("http://order-service").build();
    this.inventoryClient = webClientBuilder.baseUrl("http://inventory-service").build();
    this.mapper = mapper;
  }

  @GetMapping("/orders/{id}")
  public Mono<ResponseEntity<OrderAggregateDtoResponse>> getOrderAggregate(@PathVariable Long id) {
    // create per-request client instances (mutated from shared base) so each request has its own
    // WebClient
    WebClient inv = this.inventoryClient.mutate().build();
    WebClient ord = this.orderClient.mutate().build();

    Mono<OrderDto> orderMono =
        ord.get().uri("/api/orders/{id}", id).retrieve().bodyToMono(OrderDto.class);

    return orderMono
        .flatMap(
            order -> {
              List<Long> productIds = order.getItems().stream().map(i -> i.getProductId())
                .collect(Collectors.toList());
              Flux<ProductDto> products = Flux.fromIterable(productIds)
                      .flatMap(
                          pid ->
                              inv.get()
                                  .uri("/api/inventory/products/{id}", pid)
                                  .retrieve()
                                  .bodyToMono(ProductDto.class)
                                  .onErrorResume(e -> Mono.empty()));
              return products
                  .collectList()
                  .map(
                      list -> {
                        OrderAggregateDtoResponse agg = this.mapper.map(order);
                        agg.setProducts(list);
                        return ResponseEntity.ok(agg);
                      });
            })
        .defaultIfEmpty(ResponseEntity.notFound().build());
  }
}
