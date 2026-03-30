# Common Security

Shared Spring Security configuration.

## Components

- **BaseSecurityConfig**: Stateless session policy, CSRF disabled, health/actuator endpoints public, all others require authentication.

Services can override by defining their own `SecurityFilterChain` bean.
