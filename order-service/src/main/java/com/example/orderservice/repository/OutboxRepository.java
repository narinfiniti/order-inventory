package com.example.orderservice.repository;

import com.example.orderservice.model.Outbox;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface OutboxRepository extends ReactiveCrudRepository<Outbox, Long> {
  Flux<Outbox> findAllBySentFalseOrderByCreatedAtAsc();
  Mono<Long> countBySentFalse();
}
