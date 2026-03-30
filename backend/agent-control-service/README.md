# Build agent lifecycle management

## Endpoints

| Method | Path             | Description     |
|--------|------------------|-----------------|
| GET    | /api/v1/health   | Health check    |
| POST   | /api/v1/agents/register | Register an agent (org-scoped) |
| POST   | /api/v1/agents/{agentId}/heartbeat | Heartbeat (requires `X-Agent-Token`) |
| GET    | /api/v1/agents/{agentId}/work | Poll for work (requires `X-Agent-Token`) |
| POST   | /api/v1/agents/{agentId}/work/{workId}/result | Submit result (requires `X-Agent-Token`) |
| GET    | /api/v1/orgs/{orgId}/agents | List agents for org |
| GET    | /api/v1/orgs/{orgId}/agents/{agentId} | Agent detail |
| POST   | /api/v1/orgs/{orgId}/agents/startup-command | Generate startup command (no secrets embedded) |
| GET    | /api/v1/orgs/{orgId}/environments | Org environment inventory (filter by `applicationLabel`) |
| GET    | /api/v1/repos/{repoId}/manifest-groups | List repo manifest groups (proxied to git-integration) |

## Agent registration flow (MVP)

- **Register**: agent calls `POST /api/v1/agents/register` with org id, name, supported environments, allowlists.
- **Server returns**: `agentId` + **one-time** `registrationToken`.
- **Agent authenticates**: subsequent calls include `X-Agent-Token: <registrationToken>`.
- **Token storage**: server stores only a hash; token is not returned again.

## Work signing (MVP)

- Agent polls `GET /api/v1/agents/{agentId}/work`.
- Response includes `signature` (HMAC-SHA256 of the work item JSON).
- Agent must echo the signature back on `POST .../result`.

## Running

```bash
mvn spring-boot:run
# Accessible at http://localhost:$\{PORT\}
```
