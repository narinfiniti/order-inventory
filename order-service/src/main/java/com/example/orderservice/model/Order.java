package com.example.orderservice.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("orders")
@Data
public class Order {
  @Id private Long id;

  // Note: R2DBC does not automatically manage OneToMany cascades. Order items
  // may need separate repository operations or a custom mapping. Keep list here
  // for DTO and aggregation purposes.
  private List<OrderItem> items = new ArrayList<>();

  private String customerEmail;
  private BigDecimal totalAmount;
  private String status;
  private Instant createdAt;
  private Instant updatedAt;

  // Keep lifecycle helpers but set fields manually in use-cases when needed
  public void onCreate(Instant dateTime) {
    createdAt = dateTime;
    updatedAt = dateTime;
  }

  public void onUpdate(Instant dateTime) {
    updatedAt = dateTime;
  }

  // Explicit accessors present to ensure compilation in environments where Lombok
  // annotation processing may not run during incremental builds.
  public List<OrderItem> getItems() {
    return this.items;
  }

  public void setItems(List<OrderItem> items) {
    this.items = items;
  }

  public Long getId() {
    return this.id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getCustomerEmail() {
    return this.customerEmail;
  }

  public void setCustomerEmail(String customerEmail) {
    this.customerEmail = customerEmail;
  }

  public BigDecimal getTotalAmount() {
    return this.totalAmount;
  }

  public void setTotalAmount(BigDecimal totalAmount) {
    this.totalAmount = totalAmount;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public String getStatus() {
    return this.status;
  }

  public Instant getCreatedAt() {
    return this.createdAt;
  }

  public Instant getUpdatedAt() {
    return this.updatedAt;
  }
}
