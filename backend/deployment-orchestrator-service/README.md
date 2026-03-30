# Deployment workflow orchestration

## Endpoints

| Method | Path             | Description     |
|--------|------------------|-----------------|
| GET    | /api/v1/health   | Health check    |
| POST   | /api/v1/deployments | Create deployment run (agent-targeted) |
| GET    | /api/v1/deployments/{deploymentId} | Get deployment run |
| GET    | /api/v1/deployments/{deploymentId}/events | Timeline derived from step transitions |
| POST   | /api/v1/deployments/{deploymentId}/retry | Retry failed deployment |
| POST   | /api/v1/deployments/{deploymentId}/rollback | Request rollback |

## Running

```bash
mvn spring-boot:run
# Accessible at http://localhost:$\{PORT\}
```

## Deploy-ready gating (MVP)

A deployment is allowed only when:
- Repository is **DEPLOYABLE** per `manifest-analysis-service`
- Repository is **Kubernetes deploy-ready** (MVP rule: `k8s-summary.resourceCount > 0`)
- Selected `manifestGroupId` exists for the repo and is marked `is_deployable = true`
- Selected agent is **ACTIVE** and supports the requested `targetEnvironment`

