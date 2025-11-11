package com.example.inventoryservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import com.example.inventoryservice.config.InventoryProperties;

@SpringBootApplication
@EnableConfigurationProperties(InventoryProperties.class)
@EnableDiscoveryClient
@EnableScheduling
@ComponentScan(basePackages = {"com.example.inventoryservice", "com.example.shared"})
public class InventoryServiceApplication {
  public static void main(String[] args) {
    SpringApplication.run(InventoryServiceApplication.class, args);
  }
}
