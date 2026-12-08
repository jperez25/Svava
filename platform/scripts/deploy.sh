#!/usr/bin/env bash
# Svava local deploy to minikube.
#   deploy.sh [all]   starts Colima and minikube if needed, then runs every deploy-<service>.sh in order
#   deploy.sh down    same as teardown.sh all (see teardown.sh for one service, minikube or colima)
#   deploy.sh status  shows pods and readiness
# One service alone: platform/scripts/deploy-<service>.sh
set -euo pipefail
. "$(dirname "${BASH_SOURCE[0]}")/lib.sh"

# Deploy order; each service has its own deploy-<service>.sh. Infra (Kafka, Postgres) goes before the services when it exists.
SERVICES=(pricing market-data exchange-sim fix-gateway oms risk)

usage() { sed -n '2,6p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; exit "${1:-2}"; }

deploy_all() {
  ensure_runtime
  local svc script
  for svc in "${SERVICES[@]}"; do
    script="$ROOT/platform/scripts/deploy-$svc.sh"
    if [[ -x "$script" ]]; then "$script"; else log "skip $svc (no deploy-$svc.sh yet)"; fi
  done
}

status() {
  kubectl get namespace "$NS" >/dev/null 2>&1 || { echo "namespace $NS not deployed"; return 0; }
  kubectl -n "$NS" get pods -o wide
}

case "${1:-all}" in
  all)    deploy_all ;;
  down)   "$ROOT/platform/scripts/teardown.sh" all ;;
  status) status ;;
  -h|--help) usage 0 ;;
  *) usage ;;
esac
