package com.example.bfforchestrator.model;

import java.time.Instant;
import java.util.UUID;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("dead_letter")
@Data
@NoArgsConstructor
public class DeadLetter {
  @Id private UUID id;
  private UUID sagaId;
  private String topic;
  private String payload;
  private String error;
  private int retries;
  private Instant createdAt;

  public static DeadLetter of(com.example.bfforchestrator.model.Outbox o, String error) {
    DeadLetter d = new DeadLetter();
    d.id = java.util.UUID.randomUUID();
    d.sagaId = o.getSagaId();
    d.topic = o.getTopic();
    d.payload = o.getPayload();
    d.error = error;
    d.retries = o.getRetries();
    d.createdAt = Instant.now();
    return d;
  }
}
