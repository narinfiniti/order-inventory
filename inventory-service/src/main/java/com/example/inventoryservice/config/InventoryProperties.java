package com.example.inventoryservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "inventory")
public class InventoryProperties {
  /**
   * Global fallback threshold for low stock. If a product-specific threshold is not
   * set, this value will be used. Defaults to 10.
   */
  private Integer lowStockThreshold = 10;

  public Integer getLowStockThreshold() {
    return lowStockThreshold;
  }

  public void setLowStockThreshold(Integer lowStockThreshold) {
    this.lowStockThreshold = lowStockThreshold;
  }
}
