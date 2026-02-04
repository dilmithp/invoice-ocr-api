package com.invoiceocr.security;

import com.invoiceocr.exception.RateLimitExceededException;
import com.invoiceocr.model.entity.ApiKey;
import com.invoiceocr.repository.ApiKeyRepository;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Filter for rate limiting API requests.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

  private final ApiKeyRepository apiKeyRepository;
  private final Map<String, Bucket> bucketCache = new ConcurrentHashMap<>();

  @Value("${security.rate-limit.requests-per-minute:60}")
  private int defaultRequestsPerMinute;

  @Value("${security.rate-limit.batch-limit-per-minute:10}")
  private int batchLimitPerMinute;

  @Override
  protected void doFilterInternal(HttpServletRequest request,
      HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {

    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

    if (authentication != null && authentication.isAuthenticated()) {
      String clientId = authentication.getName();
      Bucket bucket = resolveBucket(clientId, request.getRequestURI());

      if (bucket.tryConsume(1)) {
        // Add rate limit headers
        response.setHeader("X-RateLimit-Remaining",
            String.valueOf(bucket.getAvailableTokens()));
        filterChain.doFilter(request, response);
      } else {
        log.warn("Rate limit exceeded for client: {}", clientId);
        throw new RateLimitExceededException(
            "Rate limit exceeded. Please try again later.");
      }
    } else {
      filterChain.doFilter(request, response);
    }
  }

  /**
   * Resolves or creates a rate limit bucket for the client.
   */
  private Bucket resolveBucket(String clientId, String path) {
    String bucketKey = clientId + ":" + (path.contains("/batch") ? "batch" : "default");

    return bucketCache.computeIfAbsent(bucketKey, key -> {
      int limit = key.endsWith("batch") ? batchLimitPerMinute : defaultRequestsPerMinute;

      // Check if client has custom rate limit
      Optional<ApiKey> apiKey = apiKeyRepository.findByClientId(clientId);
      if (apiKey.isPresent() && apiKey.get().getRateLimitPerMinute() != null) {
        limit = apiKey.get().getRateLimitPerMinute();
      }

      return createBucket(limit);
    });
  }

  /**
   * Creates a token bucket with the specified rate limit.
   */
  private Bucket createBucket(int requestsPerMinute) {
    Bandwidth limit = Bandwidth.classic(
        requestsPerMinute,
        Refill.greedy(requestsPerMinute, Duration.ofMinutes(1)));
    return Bucket.builder().addLimit(limit).build();
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    String path = request.getRequestURI();
    // Skip rate limiting for public endpoints
    return path.startsWith("/swagger-ui") ||
        path.startsWith("/v3/api-docs") ||
        path.equals("/api/v1/health") ||
        path.startsWith("/actuator");
  }
}
