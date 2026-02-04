package com.invoiceocr.security;

import com.invoiceocr.model.entity.ApiKey;
import com.invoiceocr.repository.ApiKeyRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Filter for API key authentication.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

  private final ApiKeyRepository apiKeyRepository;

  @Value("${security.api-key.header:X-API-Key}")
  private String apiKeyHeader;

  @Override
  protected void doFilterInternal(HttpServletRequest request,
      HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {

    String apiKey = request.getHeader(apiKeyHeader);

    // Also check for Bearer token in Authorization header
    String authHeader = request.getHeader("Authorization");
    if (apiKey == null && authHeader != null && authHeader.startsWith("Bearer ")) {
      apiKey = authHeader.substring(7);
    }

    if (apiKey != null) {
      Optional<ApiKey> apiKeyEntity = apiKeyRepository.findValidApiKey(
          apiKey, LocalDateTime.now());

      if (apiKeyEntity.isPresent()) {
        ApiKey key = apiKeyEntity.get();

        // Update last used timestamp
        apiKeyRepository.updateLastUsed(key.getId(), LocalDateTime.now());

        // Create authentication token
        List<SimpleGrantedAuthority> authorities = List.of(
            new SimpleGrantedAuthority("ROLE_API_USER"));

        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
            key.getClientId(),
            null,
            authorities);

        SecurityContextHolder.getContext().setAuthentication(authentication);
        log.debug("Authenticated client: {}", key.getClientId());
      } else {
        log.warn("Invalid or expired API key attempted");
      }
    }

    filterChain.doFilter(request, response);
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    String path = request.getRequestURI();
    // Skip filter for public endpoints
    return path.startsWith("/swagger-ui") ||
        path.startsWith("/v3/api-docs") ||
        path.equals("/api/v1/health") ||
        path.startsWith("/actuator");
  }
}
