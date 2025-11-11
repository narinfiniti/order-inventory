package com.example.apigateway.config;

import java.net.InetAddress;
import java.net.InetSocketAddress;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

@Configuration
@EnableConfigurationProperties(RateLimitProperties.class)
public class RateLimiterConfig {

  private final RateLimitProperties properties;

  public RateLimiterConfig(RateLimitProperties properties) {
    this.properties = properties;
  }

  @Bean
  public KeyResolver clientIpKeyResolver() {
    return exchange -> Mono.just(resolveClientIp(exchange));
  }

  @Bean
  public RedisRateLimiter redisRateLimiter() {
    return new RedisRateLimiter(
        properties.getReplenishRate(),
        properties.getBurstCapacity(),
        properties.getRequestedTokens());
  }

  private String resolveClientIp(ServerWebExchange exchange) {
    String forwarded = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
    if (StringUtils.hasText(forwarded)) {
      return forwarded.split(",")[0].trim();
    }

    InetSocketAddress remoteAddress = exchange.getRequest().getRemoteAddress();
    if (remoteAddress != null) {
      InetAddress address = remoteAddress.getAddress();
      if (address != null) {
        return address.getHostAddress();
      }
      return remoteAddress.getHostString();
    }

    return "anonymous";
  }
}
