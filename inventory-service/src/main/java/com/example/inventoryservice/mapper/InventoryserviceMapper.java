package com.example.inventoryservice.mapper;

import org.mapstruct.Mapper;

/**
 * MapStruct mapper which builds an OrderAggregateDtoResponse from an OrderDto. The entire source
 * OrderDto is mapped into the target's `order` property using `source = "."` and other properties
 * (like products) can be set by callers.
 */
@Mapper(componentModel = "spring")
public interface InventoryserviceMapper {

  
}
