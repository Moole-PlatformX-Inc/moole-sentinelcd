# Deploying Moole Sentinel CD

This directory contains **Dockerfiles**, a **Helm chart** for GKE, and references for CI/CD.

## Docker images

| Image name (default) | Dockerfile | Build arg |
|----------------------|------------|-----------|
| `api-gateway`, `auth-service`, … | `deploy/docker/spring-service.Dockerfile` | `MODULE` = Maven module dir name (e.g. `auth-service`) |
| `cdplatform-frontend` | `deploy/docker/frontend.Dockerfile` | `NEXT_PUBLIC_API_URL` (browser-facing API base URL) |

Build from the **repository root** (`moole-sentinelcd` / this folder):

```bash
docker build -f deploy/docker/spring-service.Dockerfile \
  --build-arg MODULE=auth-service \
  -t auth-service:local .

docker build -f deploy/docker/frontend.Dockerfile \
  --build-arg NEXT_PUBLIC_API_URL=https://api.example.com \
  -t cdplatform-frontend:local .
```

Spring Boot images use **Java 21** (Eclipse Temurin). The Dockerfile build skips tests and checkstyle for speed (`-Dcheckstyle.skip=true`).

## Google Artifact Registry (GAR)

Create a Docker repository (example):

```bash
gcloud artifacts repositories create moole-sentinelcd \
  --repository-format=docker \
  --location=us-central1 \
  --description="Moole Sentinel CD images"
```

Image reference shape:

`REGION-docker.pkg.dev/PROJECT_ID/REPOSITORY_NAME/IMAGE:TAG`

## Helm chart (GKE)

Chart path: `deploy/helm/moole-sentinelcd`.

1. **Build and push images** (see GitHub Actions workflow or manual `docker push`).
2. **Create secrets** for Postgres. Example: `SPRING_DATASOURCE_*` via `springServices.<name>.env` in `values.yaml`.
3. **Set image coordinates** (`image.registry`, `image.tag`).
4. **Frontend**: build the image with the same `NEXT_PUBLIC_API_URL` users will hit in the browser.
5. **SSO**: set auth-service env `APP_UI_BASE_URL` to the public frontend URL.

Install / upgrade:

```bash
helm upgrade --install moole-sentinelcd ./deploy/helm/moole-sentinelcd \
  --namespace moole-sentinelcd --create-namespace \
  --set image.registry=us-central1-docker.pkg.dev/PROJECT_ID/moole-sentinelcd \
  --set image.tag=main-abc1234
```

**GKE + Cloud SQL**: start from `deploy/helm/moole-sentinelcd/values-gke.example.yaml` (copy to `values-gke.yaml`). Create DB secrets first — see `deploy/helm/moole-sentinelcd/examples/`.

```bash
helm upgrade --install moole-sentinelcd ./deploy/helm/moole-sentinelcd \
  --namespace moole-sentinelcd --create-namespace \
  -f deploy/helm/moole-sentinelcd/values.yaml \
  -f deploy/helm/moole-sentinelcd/values-gke.yaml
```

Render manifests:

```bash
helm template moole-sentinelcd ./deploy/helm/moole-sentinelcd \
  --set image.registry=us-central1-docker.pkg.dev/PROJECT_ID/moole-sentinelcd \
  --set image.tag=latest
```

**Workload Identity** (example):

```yaml
serviceAccount:
  create: true
  annotations:
    iam.gke.io/gcp-service-account: moole-sentinelcd-k8s@PROJECT_ID.iam.gserviceaccount.com
```

## GitHub Actions → GAR

Workflow: `.github/workflows/docker-gar.yml` (at **this** repo root).

- **Secret**: `GCP_SA_KEY`
- **Variables**: `GAR_LOCATION`, `GAR_PROJECT_ID`, `GAR_REPOSITORY` (use `moole-sentinelcd` for the Artifact Registry repo name if you followed the example above)
- **Optional**: `FRONTEND_NEXT_PUBLIC_API_URL`

## Optional backend services

Helm `values.yaml` enables the **core** stack by default; additional Spring services are `enabled: false` until you extend **api-gateway** routes and configuration.
