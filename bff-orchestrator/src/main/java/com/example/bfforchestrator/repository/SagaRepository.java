package com.example.bfforchestrator.repository;

import java.util.UUID;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;

import com.example.bfforchestrator.model.Saga;

import reactor.core.publisher.Mono;

@Repository
public interface SagaRepository extends ReactiveCrudRepository<Saga, UUID> {
  Mono<Saga> findById(UUID id);
}
