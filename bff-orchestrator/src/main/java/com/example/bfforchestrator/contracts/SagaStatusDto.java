package com.example.bfforchestrator.contracts;

import java.time.Instant;
import java.util.UUID;
import lombok.Data;

@Data
public class SagaStatusDto {
  private UUID id;
  private String type;
  private String state;
  private String payload;
  private Instant createdAt;
  private Instant updatedAt;
}
