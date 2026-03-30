# API Gateway

Spring Cloud Gateway (reactive) on port **8080**. Routes `/api/v1/**` to backend services so the SPA can use a single `NEXT_PUBLIC_API_URL`.

## Routes (order matters)

| Predicate | Upstream (default) |
|-----------|-------------------|
| `/api/v1/auth/**` | auth-service `http://localhost:8081` |
| `/api/v1/orgs/**` | git-integration-service `http://localhost:8082` |
| `/api/v1/**` | discovery-service `http://localhost:8761` |

Override URIs with environment variables or `application.yml`:

- `cdplatform.gateway.auth-service-uri`
- `cdplatform.gateway.git-integration-uri`
- `cdplatform.gateway.discovery-service-uri`

CORS allows all origins in development (tighten for production).

## Health

Use Spring Boot Actuator: `GET /actuator/health` (not `/api/v1/health` on the gateway).

## Running

```bash
mvn spring-boot:run -pl api-gateway
```

Ensure auth (8081), git-integration (8082), and discovery (8761) are up when exercising proxied paths.
