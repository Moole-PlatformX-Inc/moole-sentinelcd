# Helm chart examples

## Database secrets (Cloud SQL)

Create secrets **before** `helm install` (or use [Secret Manager + CSI](https://cloud.google.com/secret-manager/docs/secret-manager-managed-csi-component) / External Secrets).

### Option A — `kubectl` (dev / bootstrap)

```bash
kubectl create secret generic moole-sentinelcd-auth-db \
  --namespace moole-sentinelcd \
  --from-literal=username='YOUR_DB_USER' \
  --from-literal=password='YOUR_DB_PASSWORD'

kubectl create secret generic moole-sentinelcd-git-db \
  --namespace moole-sentinelcd \
  --from-literal=username='YOUR_DB_USER' \
  --from-literal=password='YOUR_DB_PASSWORD'
```

Use distinct users if your security model requires it.

### Option B — manifest (do not commit real passwords)

See `cloudsql-secrets.example.yaml` — copy, fill in, apply once, delete the file.

## Cloud SQL instance

- Create two databases on the same instance (typical): `sentinel_auth`, `sentinel_git`.
- Ensure the DB user can connect to both (or use two users).
- The Helm example `values-gke.example.yaml` runs the **Cloud SQL Auth Proxy v2** sidecar on `127.0.0.1:5432` inside each pod that needs Postgres.
- The GKE **node pool** or **Workload Identity**–enabled service account must be allowed to open Cloud SQL connections (`roles/cloudsql.client` on the GCP service account linked via `iam.gke.io/gcp-service-account`).

## Two Cloud SQL instances

If auth and git use **different** instances, give each sidecar a different `--port` (e.g. `5432` and `5433`) and point `SPRING_DATASOURCE_URL` at `127.0.0.1` with the matching port.

## Ingress TLS on GKE

`values-gke.example.yaml` only sketches annotations. Common patterns:

- **Ingress + ManagedCertificate** (classic GKE)
- **Gateway API + Certificate Map** (newer)

Use a static IP and map DNS `REPLACE_PUBLIC_APP_HOST` / `REPLACE_PUBLIC_API_HOST` to that IP.
