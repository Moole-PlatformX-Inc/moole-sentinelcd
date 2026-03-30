package com.sentinelcd.common.security.jwt;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

/** Handles JWT token generation and validation. */
@Component
public class JwtTokenProvider {

  private static final Logger log = LoggerFactory.getLogger(JwtTokenProvider.class);

  private final SecretKey key;
  private final long expirationMs;

  public JwtTokenProvider(
      @Value("${app.jwt.secret}") String secret,
      @Value("${app.jwt.expiration-ms}") long expirationMs) {
    this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    this.expirationMs = expirationMs;
  }

  /**
   * Generates a JWT token from an authenticated principal.
   *
   * @param authentication the authenticated principal
   * @return signed JWT string
   */
  public String generateToken(Authentication authentication) {
    String email = authentication.getName();
    List<String> roles =
        authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .collect(Collectors.toList());

    Date now = new Date();
    Date expiry = new Date(now.getTime() + expirationMs);

    return Jwts.builder()
        .subject(email)
        .claim("roles", roles)
        .issuedAt(now)
        .expiration(expiry)
        .signWith(key)
        .compact();
  }

  /**
   * Extracts the email (subject) from a valid JWT token.
   *
   * @param token the JWT string
   * @return the email address
   */
  public String getEmailFromToken(String token) {
    return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();
  }

  public List<String> getRolesFromToken(String token) {
    Object raw =
        Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().get("roles");
    if (raw instanceof List<?> list) {
      return list.stream().filter(Objects::nonNull).map(String::valueOf).toList();
    }
    return List.of();
  }

  /**
   * Validates a JWT token.
   *
   * @param token the JWT string
   * @return true if valid and not expired
   */
  public boolean validateToken(String token) {
    try {
      Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
      return true;
    } catch (ExpiredJwtException ex) {
      log.warn("JWT token expired: {}", ex.getMessage());
    } catch (JwtException ex) {
      log.warn("Invalid JWT token: {}", ex.getMessage());
    }
    return false;
  }
}
