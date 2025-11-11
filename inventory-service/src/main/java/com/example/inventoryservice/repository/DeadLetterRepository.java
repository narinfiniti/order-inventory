package com.example.inventoryservice.repository;

import com.example.inventoryservice.model.DeadLetter;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;

public interface DeadLetterRepository extends ReactiveCrudRepository<DeadLetter, Long> {}
