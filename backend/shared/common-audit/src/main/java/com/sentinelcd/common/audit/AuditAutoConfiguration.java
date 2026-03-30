package com.sentinelcd.common.audit;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Auto-configuration for audit infrastructure.
 *
 * <p>Registers a {@link LoggingAuditPublisher} if no other {@link AuditPublisher} bean is present,
 * and installs the {@link AuditInterceptor} on all API paths.
 */
import org.springframework.beans.factory.ObjectProvider;

@Configuration
public class AuditAutoConfiguration implements WebMvcConfigurer {

  private final ObjectProvider<AuditInterceptor> auditInterceptorProvider;

  public AuditAutoConfiguration(ObjectProvider<AuditInterceptor> auditInterceptorProvider) {
    this.auditInterceptorProvider = auditInterceptorProvider;
  }

  @Bean
  @ConditionalOnMissingBean
  public AuditPublisher auditPublisher() {
    return new LoggingAuditPublisher();
  }

  @Bean
  public AuditInterceptor auditInterceptor(AuditPublisher auditPublisher) {
    return new AuditInterceptor(auditPublisher);
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(auditInterceptorProvider.getObject()).addPathPatterns("/api/**");
  }
}
