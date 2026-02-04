package com.invoiceocr.controller;

import com.invoiceocr.model.entity.User;
import com.invoiceocr.model.enums.Role;
import com.invoiceocr.repository.UserRepository;
import com.invoiceocr.security.JwtTokenProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Endpoints for user authentication")
public class AuthController {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtTokenProvider jwtTokenProvider;
  private final AuthenticationManager authenticationManager;

  @PostMapping("/register")
  @Operation(summary = "Register a new user")
  public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
    if (userRepository.existsByEmail(request.getEmail())) {
      throw new RuntimeException("Email already exists");
    }

    User user = User.builder()
        .email(request.getEmail())
        .password(passwordEncoder.encode(request.getPassword()))
        .role(Role.USER)
        .build();

    userRepository.save(user);

    String token = jwtTokenProvider.generateToken(user);
    return ResponseEntity.ok(AuthResponse.builder().token(token).build());
  }

  @PostMapping("/login")
  @Operation(summary = "Authenticate user")
  public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
    Authentication authentication = authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

    User user = (User) authentication.getPrincipal();
    String token = jwtTokenProvider.generateToken(user);
    return ResponseEntity.ok(AuthResponse.builder().token(token).build());
  }

  @Data
  public static class RegisterRequest {
    @NotBlank
    @Email
    private String email;
    @NotBlank
    private String password;
  }

  @Data
  public static class LoginRequest {
    @NotBlank
    @Email
    private String email;
    @NotBlank
    private String password;
  }

  @Data
  @Builder
  public static class AuthResponse {
    private String token;
  }
}
