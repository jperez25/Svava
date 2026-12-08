#!/usr/bin/env bash
# Tears down the local stack. One single-word argument, never starts anything:
#   teardown.sh <service>   removes that service from minikube and from Docker compose (e.g. pricing)
#   teardown.sh all         removes every service: deletes the svava namespace and runs compose down
#   teardown.sh minikube    stops minikube (cached images stay; deployments come back on the next deploy)
#   teardown.sh colima      stops minikube, then the Colima VM (this also stops every Docker container)
# Each step is skipped when its target is not running, so the script can be run twice safely.
set -euo pipefail
. "$(dirname "${BASH_SOURCE[0]}")/lib.sh"

usage() {
  sed -n '2,7p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'
  local services
  services="$(cd "$SERVICES_DIR" && ls -d */ 2>/dev/null | tr -d '/' | tr '\n' ' ')"
  echo "services: ${services:-none}"
  exit "${1:-2}"
}

colima_up()   { command -v colima >/dev/null && colima status >/dev/null 2>&1; }
minikube_up() { command -v minikube >/dev/null && minikube status >/dev/null 2>&1; }

# Compose only talks to a running Docker daemon; with Colima down there is nothing to remove.
compose() { colima_up && docker compose -f "$INFRA_DIR/docker-compose.yml" "$@"; }

teardown_service() {
  local svc="$1"
  [[ -d "$SERVICES_DIR/$svc" ]] || { echo "error: unknown service '$svc'" >&2; usage; }
  if minikube_up && [[ "$(kubectl config current-context 2>/dev/null)" == "minikube" ]]; then
    log "$svc: delete from minikube"
    kubectl delete -f "$SERVICES_DIR/$svc" --ignore-not-found
  else
    log "$svc: minikube is not running, skipped"
  fi
  if colima_up; then
    log "$svc: remove from Docker"
    compose rm -sf "$svc" >/dev/null 2>&1 || true
  else
    log "$svc: Colima is not running, skipped"
  fi
}

teardown_all() {
  if minikube_up && [[ "$(kubectl config current-context 2>/dev/null)" == "minikube" ]]; then
    log "delete namespace $NS"
    kubectl delete namespace "$NS" --ignore-not-found --wait=true
  else
    log "minikube is not running, skipped"
  fi
  if colima_up; then
    log "docker compose down"
    compose down
  else
    log "Colima is not running, skipped"
  fi
}

teardown_minikube() {
  if minikube_up; then log "stopping minikube"; minikube stop; else log "minikube is not running, skipped"; fi
}

teardown_colima() {
  teardown_minikube
  if colima_up; then log "stopping colima"; colima stop; else log "Colima is not running, skipped"; fi
}

[[ $# -eq 1 ]] || usage
case "$1" in
  all)     teardown_all ;;
  minikube) teardown_minikube ;;
  colima)  teardown_colima ;;
  -h|--help|help) usage 0 ;;
  *)       teardown_service "$1" ;;
esac
