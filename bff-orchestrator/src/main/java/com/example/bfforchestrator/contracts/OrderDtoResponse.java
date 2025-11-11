package com.example.bfforchestrator.contracts;

import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderDtoResponse {
  private Long id;
  private List<OrderItemDtoResponse> items;
  private String customerEmail;
  private BigDecimal totalAmount;
  private String status;
}
