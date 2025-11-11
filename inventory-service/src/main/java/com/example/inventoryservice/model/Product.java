package com.example.inventoryservice.model;

import java.math.BigDecimal;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.relational.core.mapping.Table;

@Table("products")
@Data
public class Product {
  @Id private Long id;

  private String name;
  private String description;
  private BigDecimal price;
  private Integer currentStock;
  private Integer lowStockThreshold;

  @Transient
  public boolean isLowStock() {
    return currentStock <= lowStockThreshold;
  }

  // Explicit accessors to avoid reliance on Lombok during incremental builds
  public Long getId() {
    return this.id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getName() {
    return this.name;
  }

  public String getDescription() {
    return this.description;
  }

  public java.math.BigDecimal getPrice() {
    return this.price;
  }

  public Integer getCurrentStock() {
    return this.currentStock;
  }

  public Integer getLowStockThreshold() {
    return this.lowStockThreshold;
  }

  public void setCurrentStock(Integer currentStock) {
    this.currentStock = currentStock;
  }

  public void setName(String name) {
    this.name = name;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public void setPrice(java.math.BigDecimal price) {
    this.price = price;
  }

  public void setLowStockThreshold(Integer lowStockThreshold) {
    this.lowStockThreshold = lowStockThreshold;
  }
}
