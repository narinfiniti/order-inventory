package com.example.orderservice.model;

import java.math.BigDecimal;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("order_items")
@Data
public class OrderItem {
  @Id private Long id;

  @Column("order_id")
  private Long orderId;

  private Long productId;
  private String productName;
  private Integer quantity;
  private BigDecimal unitPrice;
  private BigDecimal subtotal;

  // Explicit accessors to avoid relying solely on Lombok in all build environments
  public Integer getQuantity() {
    return this.quantity;
  }

  public BigDecimal getUnitPrice() {
    return this.unitPrice;
  }

  public Long getProductId() {
    return this.productId;
  }

  public String getProductName() {
    return this.productName;
  }

  public BigDecimal getSubtotal() {
    return this.subtotal;
  }

  public Long getId() {
    return this.id;
  }

  public Long getOrderId() {
    return this.orderId;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public void setOrderId(Long orderId) {
    this.orderId = orderId;
  }

  public void setProductId(Long productId) {
    this.productId = productId;
  }

  public void setProductName(String productName) {
    this.productName = productName;
  }

  public void setQuantity(Integer quantity) {
    this.quantity = quantity;
  }

  public void setUnitPrice(BigDecimal unitPrice) {
    this.unitPrice = unitPrice;
  }

  public void setSubtotal(BigDecimal subtotal) {
    this.subtotal = subtotal;
  }
}
