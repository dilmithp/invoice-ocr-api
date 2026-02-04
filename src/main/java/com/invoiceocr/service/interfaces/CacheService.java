package com.invoiceocr.service.interfaces;

import java.time.Duration;
import java.util.Optional;

/**
 * Generic interface for caching operations.
 * 
 * <p>
 * Follows Interface Segregation Principle - focused solely on caching
 * operations.
 * </p>
 * <p>
 * Follows Dependency Inversion Principle - high-level modules depend on this
 * abstraction.
 * </p>
 * <p>
 * Follows Open/Closed Principle - extensible for different cache
 * implementations.
 * </p>
 * 
 * @param <K> the type of cache keys
 * @param <V> the type of cache values
 */
public interface CacheService<K, V> {

  /**
   * Gets a value from cache.
   * 
   * @param key the cache key
   * @return Optional containing the value if present
   */
  Optional<V> get(K key);

  /**
   * Puts a value in cache with TTL.
   * 
   * @param key   the cache key
   * @param value the value to cache
   * @param ttl   time-to-live for the cached entry
   */
  void put(K key, V value, Duration ttl);

  /**
   * Puts a value in cache with default TTL.
   * 
   * @param key   the cache key
   * @param value the value to cache
   */
  void put(K key, V value);

  /**
   * Evicts an entry from cache.
   * 
   * @param key the cache key
   */
  void evict(K key);

  /**
   * Checks if a key exists in cache.
   * 
   * @param key the cache key
   * @return true if key exists
   */
  boolean exists(K key);

  /**
   * Clears all entries from cache.
   */
  void clear();
}
