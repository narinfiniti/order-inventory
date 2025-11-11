package com.example.bfforchestrator.mapper;

import com.example.bfforchestrator.contracts.OrderItemDtoInput;
import com.example.bfforchestrator.contracts.OrderItemDtoResponse;
import com.example.bfforchestrator.contracts.SagaStatusDto;
import com.example.bfforchestrator.model.Saga;

import java.util.List;
import org.mapstruct.Mapper;

/**
 * MapStruct mapper which builds an OrderAggregateDtoResponse from an OrderDto. The entire source
 * OrderDto is mapped into the target's `order` property using `source = "."` and other properties
 * (like products) can be set by callers.
 */
@Mapper(componentModel = "spring")
public interface OrchestratorMapper {

  OrderItemDtoResponse map(OrderItemDtoInput source);

  List<OrderItemDtoResponse> map(List<OrderItemDtoInput> source);

  SagaStatusDto map(Saga saga);
}
