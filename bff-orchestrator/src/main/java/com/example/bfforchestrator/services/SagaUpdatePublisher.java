package com.example.bfforchestrator.services;

import com.example.bfforchestrator.contracts.SagaStatusDto;
import java.util.UUID;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

@Component
public class SagaUpdatePublisher {
  private final Sinks.Many<SagaStatusDto> sink;

  public SagaUpdatePublisher() {
    this.sink = Sinks.many().multicast().onBackpressureBuffer();
  }

  public void emit(SagaStatusDto update) {
    sink.tryEmitNext(update);
  }

  public Flux<SagaStatusDto> stream(UUID sagaId) {
    return sink.asFlux().filter(update -> sagaId.equals(update.getId()));
  }
}
