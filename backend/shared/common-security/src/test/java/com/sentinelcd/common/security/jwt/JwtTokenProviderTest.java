package com.sentinelcd.common.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

class JwtTokenProviderTest {

  private static final String SECRET =
      "test-jwt-secret-key-that-is-at-least-64-bytes-long-for-hs512-algorithm-security-testing";
  private static final long EXPIRATION_MS = 3600000L;

  private JwtTokenProvider tokenProvider;

  @BeforeEach
  void setUp() {
    tokenProvider = new JwtTokenProvider(SECRET, EXPIRATION_MS);
  }

  @Nested
  @DisplayName("generateToken")
  class GenerateToken {
    @Test
    @DisplayName("should generate a non-null token")
    void shouldGenerateToken() {
      Authentication auth = createAuth("admin@example.com", "ROLE_PLATFORM_ADMIN");
      String token = tokenProvider.generateToken(auth);
      assertThat(token).isNotNull().isNotBlank();
    }
  }

  @Nested
  @DisplayName("getEmailFromToken")
  class GetEmailFromToken {
    @Test
    @DisplayName("should extract email from valid token")
    void shouldExtractEmail() {
      Authentication auth = createAuth("admin@example.com", "ROLE_PLATFORM_ADMIN");
      String token = tokenProvider.generateToken(auth);
      assertThat(tokenProvider.getEmailFromToken(token)).isEqualTo("admin@example.com");
    }
  }

  @Nested
  @DisplayName("validateToken")
  class ValidateToken {
    @Test
    @DisplayName("should return true for valid token")
    void shouldReturnTrueForValid() {
      Authentication auth = createAuth("user@example.com", "ROLE_DEVELOPER");
      String token = tokenProvider.generateToken(auth);
      assertThat(tokenProvider.validateToken(token)).isTrue();
    }

    @Test
    @DisplayName("should return false for expired token")
    void shouldReturnFalseForExpired() {
      JwtTokenProvider expiredProvider = new JwtTokenProvider(SECRET, -1000L);
      Authentication auth = createAuth("user@example.com", "ROLE_DEVELOPER");
      String token = expiredProvider.generateToken(auth);
      assertThat(tokenProvider.validateToken(token)).isFalse();
    }

    @Test
    @DisplayName("should return false for malformed token")
    void shouldReturnFalseForMalformed() {
      assertThat(tokenProvider.validateToken("not.a.valid.token")).isFalse();
    }

    @Test
    @DisplayName("should return false for token with wrong signature")
    void shouldReturnFalseForWrongSignature() {
      JwtTokenProvider otherProvider =
          new JwtTokenProvider(
              "another-secret-key-that-is-at-least-64-bytes-long-for-hs512-algorithm-other-key",
              EXPIRATION_MS);
      Authentication auth = createAuth("user@example.com", "ROLE_DEVELOPER");
      String token = otherProvider.generateToken(auth);
      assertThat(tokenProvider.validateToken(token)).isFalse();
    }
  }

  private Authentication createAuth(String email, String... roles) {
    List<SimpleGrantedAuthority> authorities =
        List.of(roles).stream().map(SimpleGrantedAuthority::new).toList();
    return new UsernamePasswordAuthenticationToken(email, null, authorities);
  }
}
