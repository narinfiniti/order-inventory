package com.example.bffaggregator.mapper;

import com.example.bffaggregator.contracts.OrderAggregateDtoResponse;
import com.example.bffaggregator.contracts.OrderDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper which builds an OrderAggregateDtoResponse from an OrderDto. The entire source
 * OrderDto is mapped into the target's `order` property using `source = "."` and other properties
 * (like products) can be set by callers.
 */
@Mapper(componentModel = "spring")
public interface AggregatorMapper {

  @Mapping(target = "products", ignore = true)
  OrderAggregateDtoResponse map(OrderDto source);
}
