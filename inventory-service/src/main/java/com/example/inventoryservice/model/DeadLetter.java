package com.example.inventoryservice.model;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("dead_letter")
public class DeadLetter {

  @Id
  private Long id;

  @Column("outbox_id")
  private Long outboxId;

  @Column("aggregate_id")
  private String aggregateId;

  @Column("topic")
  private String topic;

  @Column("payload")
  private String payload;

  @Column("error")
  private String error;

  @Column("retries")
  private int retries;

  @Column("created_at")
  private Instant createdAt = Instant.now();

  public static DeadLetter of(Outbox outbox, String error) {
    DeadLetter deadLetter = new DeadLetter();
    deadLetter.setOutboxId(outbox.getId());
    deadLetter.setAggregateId(outbox.getAggregateId());
    deadLetter.setTopic(outbox.getTopic());
    deadLetter.setPayload(outbox.getPayload());
    deadLetter.setRetries(outbox.getRetries());
    deadLetter.setError(error);
    return deadLetter;
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public Long getOutboxId() {
    return outboxId;
  }

  public void setOutboxId(Long outboxId) {
    this.outboxId = outboxId;
  }

  public String getAggregateId() {
    return aggregateId;
  }

  public void setAggregateId(String aggregateId) {
    this.aggregateId = aggregateId;
  }

  public String getTopic() {
    return topic;
  }

  public void setTopic(String topic) {
    this.topic = topic;
  }

  public String getPayload() {
    return payload;
  }

  public void setPayload(String payload) {
    this.payload = payload;
  }

  public String getError() {
    return error;
  }

  public void setError(String error) {
    this.error = error;
  }

  public int getRetries() {
    return retries;
  }

  public void setRetries(int retries) {
    this.retries = retries;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(Instant createdAt) {
    this.createdAt = createdAt;
  }
}