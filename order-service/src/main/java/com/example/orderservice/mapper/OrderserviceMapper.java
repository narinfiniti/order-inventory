package com.example.orderservice.mapper;

import com.example.orderservice.model.OrderItem;
import com.example.shared.events.order.OrderCreatedEvent;

import org.mapstruct.Mapper;

/**
 * MapStruct mapper which builds an OrderAggregateDtoResponse from an OrderDto. The entire source
 * OrderDto is mapped into the target's `order` property using `source = "."` and other properties
 * (like products) can be set by callers.
 */
@Mapper(componentModel = "spring")
public interface OrderserviceMapper {

  OrderCreatedEvent.Item map(OrderItem item);
}
