#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PID_DIR="${ROOT_DIR}/.pids"
LOG_DIR="${ROOT_DIR}/.logs"

mkdir -p "${PID_DIR}" "${LOG_DIR}"

# Load env overrides if present (for secrets like GOOGLE_OIDC_CLIENT_SECRET).
# - `.env` can be committed defaults (if you choose)
# - `.env.local` should be developer-specific and not committed
set -a
if [[ -f "${ROOT_DIR}/.env" ]]; then
  # shellcheck disable=SC1091
  source "${ROOT_DIR}/.env"
fi
if [[ -f "${ROOT_DIR}/.env.local" ]]; then
  # shellcheck disable=SC1091
  source "${ROOT_DIR}/.env.local"
fi
set +a

want() {
  local name="$1"
  shift || true
  if (($# == 0)); then
    return 0
  fi
  for arg in "$@"; do
    if [[ "${arg}" == "${name}" ]]; then
      return 0
    fi
  done
  return 1
}

is_port_free() {
  local port="$1"
  if ! command -v lsof >/dev/null 2>&1; then
    return 0
  fi
  ! lsof -t -nP -iTCP:"${port}" -sTCP:LISTEN >/dev/null 2>&1
}

wait_for_port() {
  local port="$1"
  local seconds="${2:-30}"

  if ! command -v lsof >/dev/null 2>&1; then
    return 0
  fi

  local end=$((SECONDS + seconds))
  while ((SECONDS < end)); do
    if lsof -t -nP -iTCP:"${port}" -sTCP:LISTEN >/dev/null 2>&1; then
      return 0
    fi
    sleep 0.2
  done
  return 1
}

start_proc() {
  local name="$1"
  local cmd="$2"
  local pid_file="${PID_DIR}/${name}.pid"
  local log_file="${LOG_DIR}/${name}.log"

  if [[ -f "${pid_file}" ]]; then
    local pid
    pid="$(cat "${pid_file}" || true)"
    if [[ -n "${pid}" ]] && kill -0 "${pid}" >/dev/null 2>&1; then
      echo "${name} already running (pid ${pid})"
      return 0
    fi
    rm -f "${pid_file}"
  fi

  echo "Starting ${name}..."
  (cd "${ROOT_DIR}" && nohup bash -lc "${cmd}" >"${log_file}" 2>&1 & echo $! >"${pid_file}")
  echo "  logs: ${log_file}"
}

# Optional: start only selected services (args)
REQUESTED_SERVICES=("$@")

# Infra (optional)
if command -v docker >/dev/null 2>&1; then
  (cd "${ROOT_DIR}" && docker compose up -d) || true
fi

# Backend
if want "auth-service" "${REQUESTED_SERVICES[@]}"; then
  if ! is_port_free 8081; then
    echo "Port 8081 is busy. Run ./scripts/dev-stop.sh auth-service and retry."
    exit 1
  fi
  start_proc "auth-service" "cd backend && mvn -q spring-boot:run -pl auth-service"
  wait_for_port 8081 60 || echo "auth-service did not bind to 8081 yet (check logs)"
fi

if want "git-integration-service" "${REQUESTED_SERVICES[@]}"; then
  if ! is_port_free 8082; then
    echo "Port 8082 is busy. Run ./scripts/dev-stop.sh git-integration-service and retry."
    exit 1
  fi
  start_proc "git-integration-service" "cd backend && mvn -q spring-boot:run -pl git-integration-service"
  if ! wait_for_port 8082 60; then
    echo "git-integration-service did not bind to 8082."
    echo "  - check logs: ${LOG_DIR}/git-integration-service.log"
    echo "  - common fix: create DB 'sentinel_git' on localhost:5433"
    echo "      createdb -h localhost -p 5433 -U sentinel sentinel_git"
  fi
fi

if want "discovery-service" "${REQUESTED_SERVICES[@]}"; then
  if ! is_port_free 8761; then
    echo "Port 8761 is busy. Run ./scripts/dev-stop.sh discovery-service and retry."
    exit 1
  fi
  start_proc "discovery-service" "cd backend && mvn -q spring-boot:run -pl discovery-service"
  wait_for_port 8761 60 || echo "discovery-service did not bind to 8761 yet (check logs)"
fi

if want "api-gateway" "${REQUESTED_SERVICES[@]}"; then
  if ! is_port_free 8080; then
    echo "Port 8080 is busy. Run ./scripts/dev-stop.sh api-gateway and retry."
    exit 1
  fi
  start_proc "api-gateway" "cd backend && mvn -q spring-boot:run -pl api-gateway"
  wait_for_port 8080 60 || echo "api-gateway did not bind to 8080 yet (check logs)"
fi

# Frontend
if want "frontend" "${REQUESTED_SERVICES[@]}"; then
  if is_port_free 3000; then
    start_proc "frontend" "cd frontend && npm run dev -- --port 3000"
    wait_for_port 3000 30 || echo "frontend did not bind to 3000 yet (check logs)"
  else
    echo "Port 3000 is busy; starting frontend on 3001"
    if ! is_port_free 3001; then
      echo "Port 3001 is also busy. Run ./scripts/dev-stop.sh frontend and retry."
      exit 1
    fi
    start_proc "frontend" "cd frontend && npm run dev -- --port 3001"
    wait_for_port 3001 30 || echo "frontend did not bind to 3001 yet (check logs)"
  fi
fi

echo ""
echo "Service URLs:"
echo "  auth-service:       http://localhost:8081"
echo "  git-integration:    http://localhost:8082"
echo "  discovery-service:  http://localhost:8761"
echo "  api-gateway:        http://localhost:8080"
if lsof -t -nP -iTCP:3000 -sTCP:LISTEN >/dev/null 2>&1; then
  echo "  frontend:           http://localhost:3000"
else
  echo "  frontend:           http://localhost:3001"
fi
echo "Started. To stop: ./scripts/dev-stop.sh"

