package com.invoiceocr.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Configuration for async processing thread pools.
 */
@Configuration
@EnableAsync
@Slf4j
public class AsyncConfig {

  @Value("${processing.thread-pool.core-size:4}")
  private int corePoolSize;

  @Value("${processing.thread-pool.max-size:8}")
  private int maxPoolSize;

  @Value("${processing.thread-pool.queue-capacity:100}")
  private int queueCapacity;

  /**
   * Thread pool executor for invoice processing tasks.
   */
  @Bean(name = "invoiceProcessingExecutor")
  public Executor invoiceProcessingExecutor() {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setCorePoolSize(corePoolSize);
    executor.setMaxPoolSize(maxPoolSize);
    executor.setQueueCapacity(queueCapacity);
    executor.setThreadNamePrefix("invoice-processor-");
    executor.setRejectedExecutionHandler((r, exec) -> {
      log.warn("Task rejected from invoice processing pool, queue is full");
      throw new RuntimeException("Processing queue is full. Please try again later.");
    });
    executor.initialize();

    log.info("Invoice processing executor initialized - core: {}, max: {}, queue: {}",
        corePoolSize, maxPoolSize, queueCapacity);

    return executor;
  }

  /**
   * Thread pool executor for webhook delivery tasks.
   */
  @Bean(name = "webhookExecutor")
  public Executor webhookExecutor() {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setCorePoolSize(2);
    executor.setMaxPoolSize(4);
    executor.setQueueCapacity(50);
    executor.setThreadNamePrefix("webhook-");
    executor.setRejectedExecutionHandler((r, exec) -> {
      log.warn("Webhook task rejected, queue is full");
    });
    executor.initialize();

    log.info("Webhook executor initialized");

    return executor;
  }
}
