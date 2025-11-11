package com.example.bfforchestrator.controller;

import com.example.bfforchestrator.contracts.OrderDtoInput;
import com.example.bfforchestrator.contracts.OrderDtoResponse;
import com.example.bfforchestrator.contracts.SagaStatusDto;
import com.example.bfforchestrator.services.OrderCommandGateway;
import com.example.bfforchestrator.services.SagaOrchestratorService;
import java.net.URI;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
// Align base path with API Gateway external routes (/api/orders/**, /api/sagas/**, /api/inventory/**)
@RequestMapping("/api")
public class OrchestratorController {

        private final WebClient orderClient;
        private final OrderCommandGateway orderCommandGateway;
        private final SagaOrchestratorService sagaOrchestratorService;

        public OrchestratorController(
                        WebClient.Builder webClientBuilder,
                        SagaOrchestratorService sagaOrchestratorService,
                        OrderCommandGateway orderCommandGateway) {
                this.orderClient = webClientBuilder.baseUrl("http://order-service").build();
                this.sagaOrchestratorService = sagaOrchestratorService;
                this.orderCommandGateway = orderCommandGateway;
        }

        @PostMapping("/orders")
        public Mono<ResponseEntity<OrderDtoResponse>> createOrderSync(@RequestBody OrderDtoInput orderInput) {
                return orderCommandGateway
                                .createOrder(orderInput, null)
                                .map(order -> ResponseEntity.status(HttpStatus.CREATED).body(order));
        }

        @PostMapping("/orders/async")
        public Mono<ResponseEntity<Object>> createOrderAsync(@RequestBody OrderDtoInput orderInput) {
                return sagaOrchestratorService
                                .startOrderSaga(orderInput)
                                .map(
                                                sagaId -> {
                                                        // Expose saga status via /api/sagas/{id} externally (gateway route)
                                                        URI statusUri = URI.create("/api/sagas/" + sagaId);
                                                        return ResponseEntity.accepted()
                                                                        .location(statusUri)
                                                                        .body(Map.of("sagaId", sagaId.toString(), "statusUrl", statusUri.toString()));
                                                });
        }

        @GetMapping("/sagas/{id}")
        public Mono<ResponseEntity<SagaStatusDto>> getSaga(@PathVariable UUID id) {
                return sagaOrchestratorService
                                .getSagaStatus(id)
                                .map(ResponseEntity::ok)
                                .defaultIfEmpty(ResponseEntity.notFound().build());
        }

        @GetMapping(value = "/sagas/{id}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
        public Flux<ServerSentEvent<SagaStatusDto>> streamSaga(@PathVariable UUID id) {
                return sagaOrchestratorService
                                .streamSaga(id)
                                .map(dto -> ServerSentEvent.<SagaStatusDto>builder()
                                                .event(dto.getState())
                                                .id(dto.getId().toString())
                                                .data(dto)
                                                .build());
        }

        @PutMapping("/orders/{id}/status")
        public Mono<ResponseEntity<String>> updateOrderStatus(
                        @PathVariable Long id, @RequestParam String status) {
                WebClient client = this.orderClient.mutate().build();
                return client.put()
                                .uri(uriBuilder -> uriBuilder.path("/api/orders/{id}/status")
                                                .queryParam("status", status)
                                                .build(id))
                                .retrieve()
                                .bodyToMono(String.class)
                                .map(ResponseEntity::ok)
                                .onErrorResume(e -> Mono.just(ResponseEntity.badRequest().body(e.getMessage())));
        }

        @DeleteMapping("/orders/{id}")
        public Mono<ResponseEntity<String>> deleteOrder(@PathVariable Long id) {
                WebClient client = this.orderClient.mutate().build();
                return client.delete()
                                .uri("/api/orders/{id}", id)
                                .retrieve()
                                .bodyToMono(String.class)
                                .map(ResponseEntity::ok)
                                .onErrorResume(e -> Mono.just(ResponseEntity.badRequest().body(e.getMessage())));
        }
}
