package com.example.bffaggregator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class BffAggregatorApplication {
  public static void main(String[] args) {
    SpringApplication.run(BffAggregatorApplication.class, args);
  }
}
