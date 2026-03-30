#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PID_DIR="${ROOT_DIR}/.pids"

should_stop() {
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

kill_by_port() {
  local port="$1"
  local label="$2"

  if ! command -v lsof >/dev/null 2>&1; then
    return 0
  fi

  local pids
  pids="$(lsof -t -nP -iTCP:"${port}" -sTCP:LISTEN 2>/dev/null | paste -sd' ' - || true)"
  if [[ -z "${pids}" ]]; then
    return 0
  fi

  echo "Stopping ${label} by port ${port} (pids: ${pids})..."
  # shellcheck disable=SC2086
  kill ${pids} 2>/dev/null || true
  sleep 0.5
  # shellcheck disable=SC2086
  kill -9 ${pids} 2>/dev/null || true
}

stop_proc() {
  local name="$1"
  local pid_file="${PID_DIR}/${name}.pid"
  if [[ ! -f "${pid_file}" ]]; then
    echo "${name}: not running (no pid file)"
    return 0
  fi

  local pid
  pid="$(cat "${pid_file}" || true)"
  if [[ -z "${pid}" ]]; then
    rm -f "${pid_file}"
    echo "${name}: stale pid file removed"
    return 0
  fi

  if kill -0 "${pid}" >/dev/null 2>&1; then
    echo "Stopping ${name} (pid ${pid})..."
    kill "${pid}" || true
    for _ in {1..30}; do
      if kill -0 "${pid}" >/dev/null 2>&1; then
        sleep 0.2
      else
        break
      fi
    done
    if kill -0 "${pid}" >/dev/null 2>&1; then
      echo "  ${name} did not stop gracefully; killing..."
      kill -9 "${pid}" || true
    fi
  else
    echo "${name}: not running (stale pid ${pid})"
  fi

  rm -f "${pid_file}"
}

# Optional: stop only selected services
REQUESTED_SERVICES=("$@")

# Stop well-known ports first (covers services started without pid files)
if should_stop "frontend" "${REQUESTED_SERVICES[@]}"; then
  kill_by_port 3001 "frontend"
  kill_by_port 3000 "frontend"
  stop_proc "frontend"
fi

if should_stop "git-integration-service" "${REQUESTED_SERVICES[@]}"; then
  kill_by_port 8082 "git-integration-service"
  stop_proc "git-integration-service"
fi

if should_stop "discovery-service" "${REQUESTED_SERVICES[@]}"; then
  kill_by_port 8761 "discovery-service"
  stop_proc "discovery-service"
fi

if should_stop "auth-service" "${REQUESTED_SERVICES[@]}"; then
  kill_by_port 8081 "auth-service"
  stop_proc "auth-service"
fi

if should_stop "api-gateway" "${REQUESTED_SERVICES[@]}"; then
  kill_by_port 8080 "api-gateway"
  stop_proc "api-gateway"
fi

if ((${#REQUESTED_SERVICES[@]} == 0)); then
  if command -v docker >/dev/null 2>&1; then
    # Optional: docker may be unavailable in some environments.
    (cd "${ROOT_DIR}" && docker compose down) || true
  fi
fi

echo "Stopped."

