package com.example.orderservice.service;

import com.example.shared.events.order.OrderCreatedEvent;
import com.example.shared.events.SagaCompletedEvent;
import com.example.orderservice.mapper.OrderserviceMapper;
import com.example.orderservice.model.Order;
import com.example.orderservice.model.Outbox;
import com.example.orderservice.repository.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class OrderIntegrationEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(OrderIntegrationEventPublisher.class);

    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final String orderCreatedTopic;
    private final String sagaCompletedTopic;
    private final OrderserviceMapper orderserviceMapper;
    
    public OrderIntegrationEventPublisher(
            OutboxRepository outboxRepository,
            ObjectMapper objectMapper,
            @Value("${saga.topics.order-created:order.created}") String orderCreatedTopic,
            @Value("${saga.topics.saga-completed:saga.completed}") String sagaCompletedTopic,
            OrderserviceMapper orderserviceMapper) {
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
        this.orderCreatedTopic = orderCreatedTopic;
        this.sagaCompletedTopic = sagaCompletedTopic;
        this.orderserviceMapper = orderserviceMapper;
    }

    public Mono<Void> publishOrderCreated(Order order, UUID sagaId) {
        OrderCreatedEvent event = buildEvent(order, sagaId);
        return enqueueEvent(order.getId().toString(), orderCreatedTopic, event)
                .doOnSuccess(
                        unused -> log.debug(
                                "Enqueued OrderCreatedEvent for orderId={} sagaId={}",
                                order.getId(),
                                sagaId))
                .doOnError(
                        ex -> log.error(
                                "Failed to enqueue OrderCreatedEvent for orderId={} sagaId={}",
                                order.getId(),
                                sagaId,
                                ex));
    }

    public Mono<Void> publishSagaCompleted(UUID sagaId, Order order, boolean success, String reason) {
        String finalStatus = success ? "COMPLETED" : "FAILED";
        SagaCompletedEvent event = new SagaCompletedEvent(sagaId, order.getId(), finalStatus, reason, Instant.now());
        return enqueueEvent(order.getId().toString(), sagaCompletedTopic, event)
                .doOnSuccess(
                        unused -> log.info(
                                "Enqueued SagaCompletedEvent for orderId={} sagaId={} finalStatus={}",
                                order.getId(),
                                sagaId,
                                finalStatus))
                .doOnError(
                        ex -> log.error(
                                "Failed to enqueue SagaCompletedEvent for orderId={} sagaId={} finalStatus={}",
                                order.getId(),
                                sagaId,
                                finalStatus,
                                ex));
    }

    private OrderCreatedEvent buildEvent(Order order, UUID sagaId) {
        List<OrderCreatedEvent.Item> items = order.getItems().stream()
                .map(orderserviceMapper::map)
                .toList();
        return new OrderCreatedEvent(
                sagaId,
                order.getId(),
                order.getStatus(),
                order.getCustomerEmail(),
                order.getTotalAmount(),
                items,
                Instant.now());
    }

    private Mono<Void> enqueueEvent(String aggregateId, String topic, Object event) {
        return serialize(event)
                .flatMap(
                        payload -> outboxRepository.save(Outbox.pending(aggregateId, topic, payload)))
                .then();
    }

    private Mono<String> serialize(Object event) {
        return Mono.fromCallable(() -> objectMapper.writeValueAsString(event))
                .onErrorMap(
                        throwable -> new IllegalStateException(
                                "Failed to serialize order integration event", throwable));
    }
}
