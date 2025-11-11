package com.example.orderservice.model;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("outbox")
public class Outbox {
  @Id
  private Long id;

  @Column("aggregate_id")
  private String aggregateId;

  @Column("topic")
  private String topic;

  @Column("payload")
  private String payload;

  @Column("sent")
  private boolean sent;

  @Column("retries")
  private int retries;

  @Column("created_at")
  private Instant createdAt = Instant.now();

  @Column("sent_at")
  private Instant sentAt;

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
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

  public boolean isSent() {
    return sent;
  }

  public void setSent(boolean sent) {
    this.sent = sent;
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

  public Instant getSentAt() {
    return sentAt;
  }

  public void setSentAt(Instant sentAt) {
    this.sentAt = sentAt;
  }

  public static Outbox pending(String aggregateId, String topic, String payload) {
    Outbox outbox = new Outbox();
    outbox.setAggregateId(aggregateId);
    outbox.setTopic(topic);
    outbox.setPayload(payload);
    outbox.setSent(false);
    outbox.setRetries(0);
    outbox.setCreatedAt(Instant.now());
    return outbox;
  }
}
