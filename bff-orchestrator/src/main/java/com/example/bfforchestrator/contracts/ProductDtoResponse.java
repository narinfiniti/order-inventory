package com.example.bfforchestrator.contracts;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductDtoResponse {
  private Long id;
  private String name;
  private Integer currentStock;
}
