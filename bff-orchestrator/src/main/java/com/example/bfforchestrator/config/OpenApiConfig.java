package com.example.bfforchestrator.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Bean
  public OpenAPI orchestratorOpenAPI() {
    return new OpenAPI()
        .info(new Info()
            .title("BFF Orchestrator API")
            .version("v1")
            .description("Write/orchestration endpoints coordinating multi-step workflows and sagas."));
  }
}
