#!/usr/bin/env bash
# Shared helpers for the platform scripts. Source it; do not run it.
# Env: CPUS (default 4), MEMORY in GB (default 8; minikube gets 1 GB less because the Colima VM needs some).
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
INFRA_DIR="$ROOT/platform/infra"
SERVICES_DIR="$ROOT/platform/services"
NS=svava
TIMEOUT=240s
CPUS="${CPUS:-4}"
MEMORY="${MEMORY:-8}"

log() { printf '==> %s\n' "$*"; }
die() { printf 'error: %s\n' "$*" >&2; exit 1; }

# Colima (Docker daemon) -> minikube -> namespace. Each step is skipped when it is already up.
ensure_runtime() {
  command -v colima >/dev/null   || die "colima not found"
  command -v minikube >/dev/null || die "minikube not found"
  command -v kubectl >/dev/null  || die "kubectl not found"
  if ! colima status >/dev/null 2>&1; then
    log "starting colima (${CPUS} CPUs, ${MEMORY} GB)"
    colima start --cpu "$CPUS" --memory "$MEMORY"
  fi
  if ! minikube status >/dev/null 2>&1; then
    log "starting minikube"
    minikube start --driver=docker --container-runtime=docker --cpus="$CPUS" --memory="$(((MEMORY - 1) * 1024))"
  fi
  local ctx
  ctx="$(kubectl config current-context 2>/dev/null || true)"
  [[ "$ctx" == "minikube" ]] || die "kubectl context is '${ctx:-none}', expected 'minikube'"
  kubectl apply -f "$INFRA_DIR/00-namespace.yaml" >/dev/null
}

# Builds the jar and the image straight into minikube's image store (no registry).
build_image() {
  local svc="$1"
  [[ -f "$ROOT/services/$svc/Dockerfile" ]] || die "no Dockerfile for '$svc'"
  log "$svc: build jar and image"
  # Relative paths on purpose: with absolute ones `minikube image build` silently builds nothing.
  (
    cd "$ROOT"
    ./mvnw -q -pl "services/$svc" -am package -DskipTests
    minikube image build -t "svava/$svc:dev" -f "services/$svc/Dockerfile" .
  )
  minikube image ls | grep -q "svava/$svc:dev" || die "image svava/$svc:dev was not built"
}

# Deploys one service to minikube: runtime up, image built, manifest applied, rollout restarted and awaited.
deploy_service() {
  local svc="$1"
  [[ -d "$SERVICES_DIR/$svc" ]] || die "no manifest for '$svc' in platform/services/$svc (service not implemented yet)"
  ensure_runtime
  build_image "$svc"
  log "$svc: deploy"
  kubectl apply -f "$SERVICES_DIR/$svc"
  kubectl -n "$NS" rollout restart "deployment/$svc" >/dev/null
  kubectl -n "$NS" rollout status "deployment/$svc" --timeout="$TIMEOUT"
  log "$svc: ready"
}
