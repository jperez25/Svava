#!/usr/bin/env bash
# Runs the stack in plain Docker (through Colima) with docker compose; no Kubernetes.
#   docker.sh up [service...]  starts Colima if needed, builds the jars, then compose up --build --wait
#   docker.sh down             stops and removes the containers
#   docker.sh status           shows containers and health
set -euo pipefail
. "$(dirname "${BASH_SOURCE[0]}")/lib.sh"
COMPOSE=(docker compose -f "$INFRA_DIR/docker-compose.yml")

ensure_colima() {
  command -v colima >/dev/null || die "colima not found"
  colima status >/dev/null 2>&1 || { log "starting colima (${CPUS} CPUs, ${MEMORY} GB)"; colima start --cpu "$CPUS" --memory "$MEMORY"; }
}

up() {
  ensure_colima
  local services=("$@")
  ((${#services[@]})) || services=(pricing)   # grows as services get a compose entry
  local svc
  for svc in "${services[@]}"; do
    log "$svc: build jar"
    (cd "$ROOT" && ./mvnw -q -pl "services/$svc" -am package -DskipTests)
  done
  "${COMPOSE[@]}" up -d --build --wait "${services[@]}"
}

case "${1:-}" in
  up)     shift; up "$@" ;;
  down)   ensure_colima; "${COMPOSE[@]}" down ;;
  status) ensure_colima; "${COMPOSE[@]}" ps ;;
  *) sed -n '2,6p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit 2 ;;
esac
