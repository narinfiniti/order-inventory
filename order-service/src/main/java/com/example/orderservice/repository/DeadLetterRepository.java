package com.example.orderservice.repository;

import com.example.orderservice.model.DeadLetter;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;

public interface DeadLetterRepository extends ReactiveCrudRepository<DeadLetter, Long> {}
