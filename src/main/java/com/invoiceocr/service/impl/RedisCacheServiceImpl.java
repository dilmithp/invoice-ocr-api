package com.invoiceocr.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.invoiceocr.model.dto.response.InvoiceData;
import com.invoiceocr.service.interfaces.CacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

/**
 * Implementation of CacheService using Redis for invoice data caching.
 * 
 * <p>
 * Follows Single Responsibility Principle - only handles Redis caching
 * operations.
 * </p>
 * <p>
 * Follows Liskov Substitution Principle - fully substitutable for CacheService
 * interface.
 * </p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RedisCacheServiceImpl implements CacheService<String, InvoiceData> {

  private final StringRedisTemplate redisTemplate;
  private final ObjectMapper objectMapper;

  @Value("${processing.cache.ttl-days:30}")
  private int defaultTtlDays;

  private static final String CACHE_PREFIX = "invoice:";

  @Override
  public Optional<InvoiceData> get(String key) {
    try {
      String cacheKey = buildKey(key);
      String value = redisTemplate.opsForValue().get(cacheKey);

      if (value == null) {
        log.debug("Cache miss for key: {}", key);
        return Optional.empty();
      }

      InvoiceData data = objectMapper.readValue(value, InvoiceData.class);
      log.debug("Cache hit for key: {}", key);
      return Optional.of(data);

    } catch (JsonProcessingException e) {
      log.error("Error deserializing cached value for key: {}", key, e);
      return Optional.empty();
    } catch (Exception e) {
      log.error("Error getting value from cache for key: {}", key, e);
      return Optional.empty();
    }
  }

  @Override
  public void put(String key, InvoiceData value, Duration ttl) {
    try {
      String cacheKey = buildKey(key);
      String jsonValue = objectMapper.writeValueAsString(value);
      redisTemplate.opsForValue().set(cacheKey, jsonValue, ttl);
      log.debug("Cached value for key: {} with TTL: {}", key, ttl);

    } catch (JsonProcessingException e) {
      log.error("Error serializing value for caching, key: {}", key, e);
    } catch (Exception e) {
      log.error("Error putting value in cache for key: {}", key, e);
    }
  }

  @Override
  public void put(String key, InvoiceData value) {
    put(key, value, Duration.ofDays(defaultTtlDays));
  }

  @Override
  public void evict(String key) {
    try {
      String cacheKey = buildKey(key);
      Boolean deleted = redisTemplate.delete(cacheKey);
      log.debug("Evicted key: {}, deleted: {}", key, deleted);
    } catch (Exception e) {
      log.error("Error evicting key from cache: {}", key, e);
    }
  }

  @Override
  public boolean exists(String key) {
    try {
      String cacheKey = buildKey(key);
      Boolean exists = redisTemplate.hasKey(cacheKey);
      return Boolean.TRUE.equals(exists);
    } catch (Exception e) {
      log.error("Error checking cache existence for key: {}", key, e);
      return false;
    }
  }

  @Override
  public void clear() {
    try {
      // Use pattern to delete all invoice cache keys
      var keys = redisTemplate.keys(CACHE_PREFIX + "*");
      if (keys != null && !keys.isEmpty()) {
        redisTemplate.delete(keys);
        log.info("Cleared {} cache entries", keys.size());
      }
    } catch (Exception e) {
      log.error("Error clearing cache", e);
    }
  }

  /**
   * Builds the full cache key with prefix.
   */
  private String buildKey(String key) {
    return CACHE_PREFIX + key;
  }
}
