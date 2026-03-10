package com.incode.companysearchservice.integration.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;

@Configuration
public class TestAsyncConfig {

  @Bean(name = "asyncExecutor")
  @Primary
  public TaskExecutor asyncExecutor() {
    return new SyncTaskExecutor();
  }
}
