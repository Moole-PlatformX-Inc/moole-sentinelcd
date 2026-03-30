package com.sentinelcd.common.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

  @Mock private JwtTokenProvider tokenProvider;
  @Mock private UserDetailsService userDetailsService;
  @Mock private HttpServletRequest request;
  @Mock private HttpServletResponse response;
  @Mock private FilterChain filterChain;
  @InjectMocks private JwtAuthenticationFilter filter;

  @Test
  @DisplayName("should set authentication when valid token present")
  void shouldAuthenticateWithValidToken() throws Exception {
    when(request.getHeader("Authorization")).thenReturn("Bearer valid-token");
    when(tokenProvider.validateToken("valid-token")).thenReturn(true);
    when(tokenProvider.getEmailFromToken("valid-token")).thenReturn("admin@example.com");
    when(userDetailsService.loadUserByUsername("admin@example.com"))
        .thenReturn(
            new User(
                "admin@example.com",
                "hash",
                List.of(new SimpleGrantedAuthority("ROLE_PLATFORM_ADMIN"))));

    filter.doFilterInternal(request, response, filterChain);

    verify(filterChain).doFilter(request, response);
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("should not set authentication when no token")
  void shouldNotAuthenticateWithoutToken() throws Exception {
    when(request.getHeader("Authorization")).thenReturn(null);

    filter.doFilterInternal(request, response, filterChain);

    verify(filterChain).doFilter(request, response);
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }

  @Test
  @DisplayName("should not set authentication when invalid token")
  void shouldNotAuthenticateWithInvalidToken() throws Exception {
    when(request.getHeader("Authorization")).thenReturn("Bearer bad-token");
    when(tokenProvider.validateToken("bad-token")).thenReturn(false);

    filter.doFilterInternal(request, response, filterChain);

    verify(filterChain).doFilter(request, response);
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }

  @Test
  @DisplayName("should return null when authorization header has no Bearer prefix")
  void shouldReturnNullForNonBearerHeader() {
    when(request.getHeader("Authorization")).thenReturn("Basic abc123");
    assertThat(filter.extractToken(request)).isNull();
  }

  @Test
  @DisplayName("should extract token from Bearer header")
  void shouldExtractTokenFromBearerHeader() {
    when(request.getHeader("Authorization")).thenReturn("Bearer my-token");
    assertThat(filter.extractToken(request)).isEqualTo("my-token");
  }
}
