#!/usr/bin/env bash
# Deploys only the pricing service to minikube (starts Colima and minikube if needed). Run it alone to test the service in isolation.
set -euo pipefail
. "$(dirname "${BASH_SOURCE[0]}")/lib.sh"
deploy_service pricing
