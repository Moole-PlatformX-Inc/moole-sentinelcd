package com.sentinelcd.common.security.jwt;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/** Filter that extracts and validates JWT tokens from the Authorization header. */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
  private static final String BEARER_PREFIX = "Bearer ";

  private final JwtTokenProvider tokenProvider;
  private final ObjectProvider<UserDetailsService> userDetailsServiceProvider;

  public JwtAuthenticationFilter(JwtTokenProvider tokenProvider, UserDetailsService userDetailsService) {
    this(
        tokenProvider,
        new ObjectProvider<>() {
          @Override
          public @NonNull UserDetailsService getObject(@NonNull Object... args) {
            return java.util.Objects.requireNonNull(userDetailsService);
          }

          @Override
          public @NonNull UserDetailsService getObject() {
            return java.util.Objects.requireNonNull(userDetailsService);
          }

          @Override
          public UserDetailsService getIfAvailable() {
            return userDetailsService;
          }

          @Override
          public UserDetailsService getIfUnique() {
            return userDetailsService;
          }

          @Override
          public java.util.Iterator<UserDetailsService> iterator() {
            return java.util.List.of(java.util.Objects.requireNonNull(userDetailsService)).iterator();
          }
        });
  }

  @Autowired
  public JwtAuthenticationFilter(
      JwtTokenProvider tokenProvider, ObjectProvider<UserDetailsService> userDetailsServiceProvider) {
    this.tokenProvider = tokenProvider;
    this.userDetailsServiceProvider = userDetailsServiceProvider;
  }

  @Override
  protected void doFilterInternal(
      @NonNull HttpServletRequest request,
      @NonNull HttpServletResponse response,
      @NonNull FilterChain filterChain)
      throws ServletException, IOException {
    String token = extractToken(request);

    if (token != null && tokenProvider.validateToken(token)) {
      String email = tokenProvider.getEmailFromToken(token);
      UserDetails userDetails = resolveUserDetailsOrClaims(token, email);

      UsernamePasswordAuthenticationToken authentication =
          new UsernamePasswordAuthenticationToken(
              userDetails, null, userDetails.getAuthorities());
      authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
      SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    filterChain.doFilter(request, response);
  }

  String extractToken(HttpServletRequest request) {
    String header = request.getHeader("Authorization");
    if (StringUtils.hasText(header) && header.startsWith(BEARER_PREFIX)) {
      return header.substring(BEARER_PREFIX.length());
    }
    return null;
  }

  private UserDetails resolveUserDetailsOrClaims(String token, String email) {
    UserDetailsService uds = userDetailsServiceProvider.getIfAvailable();
    if (uds != null) {
      try {
        return uds.loadUserByUsername(email);
      } catch (UsernameNotFoundException ex) {
        log.debug("UserDetailsService could not load {}, falling back to JWT roles claim", email);
      }
    }

    List<SimpleGrantedAuthority> authorities =
        tokenProvider.getRolesFromToken(token).stream().map(SimpleGrantedAuthority::new).toList();
    return new org.springframework.security.core.userdetails.User(email, "", authorities);
  }
}
