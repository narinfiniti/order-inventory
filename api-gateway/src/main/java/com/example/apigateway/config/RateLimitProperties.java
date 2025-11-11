package com.example.apigateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gateway.rate-limit")
public class RateLimitProperties {

  /** Tokens added to the bucket each second. */
  private int replenishRate = 20;

  /** Maximum burst size allowed before throttling. */
  private int burstCapacity = 40;

  /** Tokens consumed per request. */
  private int requestedTokens = 1;

  public int getReplenishRate() {
    return replenishRate;
  }

  public void setReplenishRate(int replenishRate) {
    this.replenishRate = replenishRate;
  }

  public int getBurstCapacity() {
    return burstCapacity;
  }

  public void setBurstCapacity(int burstCapacity) {
    this.burstCapacity = burstCapacity;
  }

  public int getRequestedTokens() {
    return requestedTokens;
  }

  public void setRequestedTokens(int requestedTokens) {
    this.requestedTokens = requestedTokens;
  }
}
