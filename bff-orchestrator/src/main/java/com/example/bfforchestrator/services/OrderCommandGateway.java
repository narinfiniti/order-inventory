package com.example.bfforchestrator.services;

import com.example.bfforchestrator.contracts.OrderDtoInput;
import com.example.bfforchestrator.contracts.OrderDtoResponse;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
public class OrderCommandGateway {
  private final WebClient orderClient;

  public OrderCommandGateway(WebClient.Builder webClientBuilder) {
    this.orderClient = webClientBuilder.baseUrl("http://order-service").build();
  }

  public Mono<OrderDtoResponse> createOrder(OrderDtoInput input, UUID sagaId) {
    WebClient.RequestBodySpec request = orderClient.post().uri("/api/orders");

    if (sagaId != null) {
      request = request.header("X-Saga-Id", sagaId.toString());
    }

    return request
        .bodyValue(input)
        .retrieve()
        .bodyToMono(OrderDtoResponse.class);
  }
}
