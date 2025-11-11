package com.example.bfforchestrator.repository;

import java.util.UUID;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;

import com.example.bfforchestrator.model.DeadLetter;

@Repository
public interface DeadLetterRepository extends ReactiveCrudRepository<DeadLetter, UUID> {}
