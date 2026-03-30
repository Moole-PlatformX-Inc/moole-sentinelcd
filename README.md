# Continuous Delivery Platform

A production-grade Continuous Delivery platform built as a monorepo.

## Architecture

```
continuous-delivery-platform/
├── frontend/                          # Next.js App Router UI
├── backend/
│   ├── api-gateway/                   # API Gateway (routing, rate limiting)
│   ├── auth-service/                  # Authentication & Authorization
│   ├── git-integration-service/       # Git provider integrations (GitHub, GitLab, Bitbucket)
│   ├── discovery-service/             # Service discovery (Eureka)
│   ├── manifest-analysis-service/     # CI/CD manifest parsing & analysis
│   ├── deployment-orchestrator-service/ # Deployment workflow orchestration
│   ├── runtime-cluster-service/       # Kubernetes cluster management
│   ├── log-streaming-service/         # Real-time log streaming
│   ├── agent-control-service/         # Build agent lifecycle management
│   ├── artifact-generation-service/   # Build artifact generation & storage
│   └── shared/
│       ├── common-api/                # Shared API models (error/success responses)
│       ├── common-security/           # Shared security configuration
│       ├── common-audit/              # Audit trail framework
│       └── common-test/               # Shared test infrastructure (Testcontainers)
├── agent/                             # Build agent (runner)
├── infra/                             # Infrastructure-as-Code (Terraform, Helm)
└── docs/                              # Documentation
```

## Tech Stack

| Layer      | Technology                                          |
|------------|-----------------------------------------------------|
| Frontend   | Next.js 15 (App Router), TypeScript, Tailwind, shadcn/ui |
| Backend    | Java 21, Spring Boot 3.3, Spring Cloud              |
| Database   | PostgreSQL 16                                       |
| Cache      | Redis 7                                             |
| Testing    | Vitest, Playwright, JUnit 5, Mockito, Testcontainers|
| CI/CD      | GitHub Actions                                      |

## Prerequisites

- **Node.js** >= 20
- **Java** >= 21
- **Maven** >= 3.9
- **Docker** & **Docker Compose**

## Quick Start

```bash
# Start infrastructure
docker compose up -d

# Backend
cd backend
mvn clean install

# Frontend
cd frontend
npm install
npm run dev
```

## Development

### Backend

All backend services are built using Maven from the `backend/` directory:

```bash
cd backend
mvn clean verify          # Build + test + coverage
mvn spotless:apply        # Format code
mvn checkstyle:check      # Lint
```

### Frontend

```bash
cd frontend
npm run dev               # Start dev server
npm run test              # Run Vitest unit tests
npm run test:e2e          # Run Playwright E2E tests
npm run lint              # ESLint
npm run format            # Prettier
```

## API

All backend APIs are served under `/api/v1`. See individual service READMEs for endpoint details.

## License

Copyright © 2026 Acme Corp. All rights reserved.
