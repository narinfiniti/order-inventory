package com.example.inventoryservice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.inventoryservice.model.Outbox;
import com.example.inventoryservice.repository.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import com.example.shared.events.inventory.InventoryReservationCompletedEvent;

class InventoryIntegrationEventPublisherTest {

  private OutboxRepository outboxRepository;
  private InventoryIntegrationEventPublisher publisher;
  private ObjectMapper objectMapper;

  @BeforeEach
  void setUp() {
    outboxRepository = Mockito.mock(OutboxRepository.class);
    objectMapper = new ObjectMapper().findAndRegisterModules();
    publisher =
        new InventoryIntegrationEventPublisher(
            outboxRepository, objectMapper, "inventory.reservation.completed");
  }

  @Test
  void publishReservationCompleted_enqueuesOutboxRecord() throws Exception {
    UUID sagaId = UUID.randomUUID();
    Long orderId = 99L;
    List<InventoryReservationCompletedEvent.Item> items =
        List.of(new InventoryReservationCompletedEvent.Item(1L, 2, 5));

    when(outboxRepository.save(Mockito.any(Outbox.class)))
        .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

    StepVerifier.create(
            publisher.publishReservationCompleted(orderId, sagaId, true, null, items))
        .verifyComplete();

    ArgumentCaptor<Outbox> captor = ArgumentCaptor.forClass(Outbox.class);
    verify(outboxRepository).save(captor.capture());

    Outbox saved = captor.getValue();
    assertThat(saved.getAggregateId()).isEqualTo(orderId.toString());
    assertThat(saved.getTopic()).isEqualTo("inventory.reservation.completed");
    assertThat(saved.getPayload()).isNotBlank();

    InventoryReservationCompletedEvent payload =
        objectMapper.readValue(saved.getPayload(), InventoryReservationCompletedEvent.class);
    assertThat(payload.orderId()).isEqualTo(orderId);
    assertThat(payload.sagaId()).isEqualTo(sagaId);
    assertThat(payload.success()).isTrue();
    assertThat(payload.items()).hasSize(1);
  }
}
