package com.incode.companysearchservice.verification.infrastructure.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "cache.ttl")
public record CacheProperties(
    IdempotencyTtl idempotency, QueryTtl query, @Min(1) @DefaultValue("30") int lockTimeout) {
  public record IdempotencyTtl(
      @Min(1) @DefaultValue("86400") long success,
      @Min(1) @DefaultValue("86400") long noResults,
      @Min(1) @DefaultValue("60") long serviceUnavailable) {}

  public record QueryTtl(
      @Min(1) @DefaultValue("600") long freeResults,
      @Min(1) @DefaultValue("3600") long premiumResults) {}
}
