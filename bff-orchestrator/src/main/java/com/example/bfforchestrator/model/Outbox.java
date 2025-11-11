package com.example.bfforchestrator.model;

import java.time.Instant;
import java.util.UUID;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("outbox")
@Data
@NoArgsConstructor
public class Outbox {
  @Id private UUID id;
  private UUID sagaId;
  private String topic;
  private String payload;
  private boolean sent;
  private int retries;
  private Instant createdAt;
  private Instant sentAt;

  public static Outbox of(UUID sagaId, String topic, String payload) {
    Outbox o = new Outbox();
    o.id = UUID.randomUUID();
    o.sagaId = sagaId;
    o.topic = topic;
    o.payload = payload;
    o.sent = false;
    o.retries = 0;
    o.createdAt = Instant.now();
    return o;
  }
}
