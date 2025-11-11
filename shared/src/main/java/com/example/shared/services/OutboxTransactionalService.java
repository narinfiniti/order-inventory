package com.example.shared.services;

import java.util.Objects;
import java.util.function.Function;
import org.springframework.r2dbc.connection.R2dbcTransactionManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

/**
 * Generic helper that guarantees a domain aggregate and its outbox message are persisted within the
 * same R2DBC transaction. The service is intentionally small so individual services can provide
 * their own repositories/entities while reusing the transactional choreography logic.
 */
@Service
public class OutboxTransactionalService {

  private final TransactionalOperator txOperator;

  public OutboxTransactionalService(R2dbcTransactionManager txManager) {
    this.txOperator = TransactionalOperator.create(txManager);
  }

  /**
   * Execute a domain write followed by any outbox persistence inside a single transaction.
   *
   * @param domainSave reactive operation that writes the domain entity and returns the persisted
   *     value
   * @param outboxWriter callback that persists the outbox messages. It receives the saved domain
   *     object so callers can build context-sensitive payloads.
   */
  public <T> Mono<T> saveWithOutbox(Mono<T> domainSave, Function<T, Mono<Void>> outboxWriter) {
    Objects.requireNonNull(domainSave, "domainSave is required");
    Objects.requireNonNull(outboxWriter, "outboxWriter is required");

    return txOperator.transactional(
        domainSave.flatMap(saved -> outboxWriter.apply(saved).thenReturn(saved)));
  }

  /**
   * Convenience overload when the outbox write does not depend on the saved domain entity.
   */
  public <T> Mono<T> saveWithOutbox(Mono<T> domainSave, Mono<Void> outboxWrite) {
    Objects.requireNonNull(outboxWrite, "outboxWrite is required");
    return saveWithOutbox(domainSave, ignored -> outboxWrite);
  }
}
