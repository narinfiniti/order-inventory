package com.example.bfforchestrator.services;

import static org.junit.jupiter.api.Assertions.*;

import com.example.bfforchestrator.model.Outbox;
import com.example.bfforchestrator.repository.OutboxRepository;
import java.time.Duration;
import java.util.Collections;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
public class OutboxPublisherIT {

  static final KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.5.0"));

  @BeforeAll
  public static void setupAll() {
    kafka.start();
  }

  @AfterAll
  public static void tearDownAll() {
    kafka.stop();
  }

  @DynamicPropertySource
  static void registerProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    registry.add("spring.r2dbc.url", () -> "r2dbc:h2:mem:///testdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE");
  }

  @Autowired
  private OutboxRepository outboxRepository;
  @Autowired
  private OutboxPublisher outboxPublisher;
  @Autowired
  private R2dbcEntityTemplate template;

  @Test
  public void e2e_outbox_publishes_to_kafka_and_marks_sent() throws Exception {
    // create tables for Outbox and DeadLetter
    template.getDatabaseClient()
        .sql(
            "CREATE TABLE IF NOT EXISTS outbox (id UUID PRIMARY KEY, saga_id UUID, topic VARCHAR(255), payload CLOB, sent BOOLEAN, retries INTEGER, created_at TIMESTAMP, sent_at TIMESTAMP)")
        .then()
        .block();

    template.getDatabaseClient()
        .sql(
            "CREATE TABLE IF NOT EXISTS dead_letter (id UUID PRIMARY KEY, saga_id UUID, topic VARCHAR(255), payload CLOB, error VARCHAR(1024), retries INTEGER, created_at TIMESTAMP)")
        .then()
        .block();

    // prepare an Outbox row
    Outbox o = Outbox.of(UUID.randomUUID(), "test-topic", "hello-world");
    outboxRepository.save(o).block();

    // prepare a simple Kafka consumer to verify the message
    Properties props = new Properties();
    props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
    props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-group-" + UUID.randomUUID());
    props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
    props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
    props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());

    try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
      consumer.subscribe(Collections.singletonList("test-topic"));

      // trigger publisher synchronously
      outboxPublisher.publishPending();

      // poll for record (wait up to 10s)
      ConsumerRecords<String, String> records = consumer.poll(Duration.ofSeconds(10));
      assertFalse(records.isEmpty(), "Expected at least one Kafka record");
      assertEquals("hello-world", records.iterator().next().value());
    }

    // assert outbox marked as sent
    Outbox saved = outboxRepository.findById(o.getId()).block();
    assertNotNull(saved);
    assertTrue(saved.isSent(), "Outbox should be marked sent");
  }

  @Configuration
  static class TestConfig {
    // Wrap the real ProducerFactory-backed KafkaTemplate so its send(...) returns
    // CompletableFuture
    @Bean
    KafkaTemplate<String, String> kafkaTemplate(ProducerFactory<String, String> pf, Environment env) {
      // use default properties from env (spring.kafka.bootstrap-servers)
      return new KafkaTemplate<>(pf) {
        @Override        
        public CompletableFuture<SendResult<String, String>> send(String topic, String data) {
          Object result = super.send(topic, data);
          if (result instanceof CompletableFuture) {
            @SuppressWarnings("unchecked")
            CompletableFuture<SendResult<String, String>> cf = (CompletableFuture<SendResult<String, String>>) result;
            return cf;
          }
          CompletableFuture<SendResult<String, String>> failed = new CompletableFuture<>();
          failed.completeExceptionally(
              new IllegalStateException("Unsupported send result type: " + result.getClass()));
          return failed;
        }
      };
    }
  }
}
