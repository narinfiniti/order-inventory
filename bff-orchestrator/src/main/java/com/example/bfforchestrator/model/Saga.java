package com.example.bfforchestrator.model;

import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

@Table("sagas")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Saga {
  @Id private UUID id;
  private String type;
  private String state;
  private String payload; // JSON payload
  private Instant createdAt;
  private Instant updatedAt;
  @Version private Long version;

  public static Saga create(String type, String payload) {
    Saga s = new Saga();
    s.id = UUID.randomUUID();
    s.type = type;
    s.state = "PENDING";
    s.payload = payload;
    s.createdAt = Instant.now();
    s.updatedAt = Instant.now();
    return s;
  }
}
