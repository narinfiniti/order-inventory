package com.example.bfforchestrator.repository;

import java.util.UUID;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;

import com.example.bfforchestrator.model.Outbox;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface OutboxRepository extends ReactiveCrudRepository<Outbox, UUID> {
  Flux<Outbox> findAllBySentFalseOrderByCreatedAtAsc();
  Mono<Long> countBySentFalse();
}
