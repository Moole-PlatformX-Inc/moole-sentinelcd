# Backend — Continuous Delivery Platform

Multi-module Maven project containing all backend microservices and shared libraries.

## Architecture

| Service                         | Port  | Description                         |
|---------------------------------|-------|-------------------------------------|
| api-gateway                     | 8080  | API routing and rate limiting       |
| auth-service                    | 8081  | Authentication & Authorization      |
| git-integration-service         | 8082  | Git provider integrations           |
| discovery-service               | 8761  | Service discovery (Eureka)          |
| manifest-analysis-service       | 8083  | CI/CD manifest parsing & analysis   |
| deployment-orchestrator-service | 8084  | Deployment workflow orchestration   |
| runtime-cluster-service         | 8085  | Kubernetes cluster management       |
| log-streaming-service           | 8086  | Real-time log streaming             |
| agent-control-service           | 8087  | Build agent lifecycle management    |
| artifact-generation-service     | 8088  | Build artifact generation & storage |

## Shared Libraries

| Library          | Description                                |
|------------------|--------------------------------------------|
| common-api       | Error/success response models, exceptions  |
| common-security  | Base Spring Security configuration         |
| common-audit     | Audit event framework and interceptor      |
| common-test      | Testcontainers base class for integration  |

## Build

```bash
mvn clean verify          # Build + test + coverage
mvn spotless:apply        # Format code
mvn checkstyle:check      # Lint
```

## Code Quality

- **Spotless**: Google Java Format
- **Checkstyle**: Google Checks
- **JaCoCo**: 100% line and branch coverage enforcement
