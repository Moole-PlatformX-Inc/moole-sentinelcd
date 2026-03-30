package com.sentinelcd.discovery.support;

import com.sentinelcd.common.security.jwt.JwtAuthenticationFilter;
import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.core.userdetails.UserDetailsService;

/**
 * Single JWT filter bean for sliced WebMvc tests (avoids duplicate {@code TestJwtBeans} nested
 * classes colliding in the shared test context).
 */
@TestConfiguration
public class DiscoveryMvcTestConfig {

  @Bean
  JwtAuthenticationFilter jwtAuthenticationFilter(
      JwtTokenProvider jwtTokenProvider, UserDetailsService userDetailsService) {
    return new JwtAuthenticationFilter(jwtTokenProvider, userDetailsService);
  }
}
