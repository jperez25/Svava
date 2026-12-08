#!/usr/bin/env bash
# Forwards the minikube services to localhost so tests and tools can reach them. Ctrl-C stops every forward.
#   port-forward.sh        foreground
#   port-forward.sh down   kills stale forwards of the svava namespace
# Default local ports: pricing 8081 (override with PRICING_PORT).
set -euo pipefail
NS=svava
PIDS=()
log() { printf '==> %s\n' "$*"; }
die() { printf 'error: %s\n' "$*" >&2; exit 1; }

case "${1:-}" in
  down|-down|--down)
    if pkill -f "kubectl -n $NS port-forward"; then log "killed stale port-forwards"; else log "no port-forwards running"; fi
    exit 0 ;;
  "") ;;
  *) die "unknown argument '$1' (usage: port-forward.sh [down])" ;;
esac

[[ "$(kubectl config current-context 2>/dev/null || true)" == "minikube" ]] || die "kubectl context is not 'minikube'"
stop_all() { trap - INT TERM EXIT; ((${#PIDS[@]})) && kill "${PIDS[@]}" 2>/dev/null || true; log "port-forwards stopped"; }
trap stop_all INT TERM EXIT

# forward <resource> <local port> <remote port>
forward() {
  kubectl -n "$NS" get "$1" >/dev/null 2>&1 || { log "skip $1 (not deployed)"; return; }
  lsof -iTCP:"$2" -sTCP:LISTEN >/dev/null 2>&1 && die "local port $2 is already in use (needed for $1)"
  kubectl -n "$NS" port-forward "$1" "$2:$3" >/dev/null &
  PIDS+=("$!")
  log "$1 -> localhost:$2"
}

forward svc/pricing "${PRICING_PORT:-8081}" 8081

((${#PIDS[@]})) || die "nothing to forward"
log "ready; press Ctrl-C to stop"
# Polling, because the stock macOS bash (3.2) has no "wait -n".
while true; do
  for pid in "${PIDS[@]}"; do kill -0 "$pid" 2>/dev/null || die "a port-forward exited; restart this script"; done
  sleep 2
done
