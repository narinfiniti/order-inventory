package com.example.bfforchestrator.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.example.bfforchestrator.model.Outbox;
import com.example.bfforchestrator.model.Saga;
import com.example.bfforchestrator.repository.OutboxRepository;
import com.example.bfforchestrator.repository.SagaRepository;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.example.shared.services.OutboxTransactionalService;
import io.r2dbc.spi.ConnectionFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.r2dbc.DataR2dbcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.r2dbc.connection.R2dbcTransactionManager;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@DataR2dbcTest
@Import(OutboxTransactionalService.class)
public class OutboxTransactionalServiceAtomicityTest {

  @DynamicPropertySource
  static void registerProps(DynamicPropertyRegistry r) {
    r.add("spring.r2dbc.url", () -> "r2dbc:h2:mem:///atomicdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE");
  }

  @Autowired private OutboxTransactionalService outboxTransactionalService;
  @Autowired private SagaRepository sagaRepository;
  @Autowired private R2dbcEntityTemplate template;

  @MockBean private OutboxRepository outboxRepository;

  @TestConfiguration
  static class Config {
    @Bean
    public R2dbcTransactionManager transactionManager(ConnectionFactory cf) {
      return new R2dbcTransactionManager(cf);
    }
  }

  @BeforeEach
  public void createTables() {
    template
        .getDatabaseClient()
        .sql(
            "CREATE TABLE IF NOT EXISTS sagas (id UUID PRIMARY KEY, type VARCHAR(255), state VARCHAR(255), payload CLOB, created_at TIMESTAMP, updated_at TIMESTAMP, version BIGINT)")
        .then()
        .block();
  }

  @Test
  public void whenOutboxSaveFails_thenSagaNotPersisted() {
    // Arrange: outbox repo will fail when saving outbox messages
  // stub both saveAll signatures to fail
  @SuppressWarnings("unchecked")
  org.reactivestreams.Publisher<com.example.bfforchestrator.model.Outbox> anyPublisher =
    (org.reactivestreams.Publisher<com.example.bfforchestrator.model.Outbox>) any(org.reactivestreams.Publisher.class);
  when(outboxRepository.saveAll(anyPublisher))
    .thenReturn(Flux.error(new RuntimeException("simulated outbox failure")));
  when(outboxRepository.save(any(com.example.bfforchestrator.model.Outbox.class)))
    .thenReturn(Mono.error(new RuntimeException("simulated outbox failure")));

    Saga saga = Saga.create("TEST", "{}");
  Outbox outbox = Outbox.of(saga.getId(), "t", "p");

    // Act
    Mono<Saga> domainSave = sagaRepository.save(saga);
    try {
    outboxTransactionalService
      .saveWithOutbox(
        domainSave,
        saved -> outboxRepository.saveAll(Collections.singletonList(outbox)).then())
      .block();
      fail("Expected exception due to outbox save failure");
    } catch (Exception ex) {
      // expected
    }

    // Assert: saga should not be found in DB because whole transaction rolled back
    Saga found = sagaRepository.findById(saga.getId()).block();
    assertNull(found, "Saga should not be persisted when outbox save fails");
  }
}
