package com.sentinelcd.common.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Baseline security configuration shared across all microservices.
 *
 * <p>This provides a sensible default: stateless sessions, CSRF disabled (API-only services),
 * and the actuator/health endpoints are publicly accessible.
 *
 * <p>Individual services can override this by defining their own {@link SecurityFilterChain}.
 */
@Configuration
@EnableWebSecurity
public class BaseSecurityConfig {

  /**
   * Default security filter chain: permits health and actuator endpoints,
   * requires authentication for all other requests.
   *
   * @param http the HttpSecurity to configure
   * @return the built SecurityFilterChain
   * @throws Exception if an error occurs during configuration
   */
  @Bean
  public SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http) throws Exception {
    http.csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers(
                        "/api/v1/health",
                        "/actuator/**",
                        "/actuator/health",
                        "/actuator/health/**")
                    .permitAll()
                    .anyRequest()
                    .authenticated());
    return http.build();
  }
}
