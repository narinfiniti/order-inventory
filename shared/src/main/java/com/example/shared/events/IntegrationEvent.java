package com.example.shared.events;

/**
 * Marker interface for cross-service integration events published via Kafka.
 * Concrete events (e.g., OrderCreated, InventoryReserved, SagaCompleted) should implement this.
 */
public interface IntegrationEvent {
    /**
     * A stable event type identifier (e.g. "order.created").
     */
    String type();
}
