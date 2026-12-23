#!/usr/bin/env bash
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DIST_DIR="$ROOT_DIR/.camunda-distribution"
COMPOSE_FILE="$(find "$DIST_DIR" -maxdepth 4 -type f \( -name docker-compose.yaml -o -name docker-compose.yml \) 2>/dev/null | head -n 1)"
if [[ -z "$COMPOSE_FILE" ]]; then
  echo "Camunda Compose distribution not found. Nothing to stop."
  exit 0
fi
COMPOSE_DIR="$(dirname "$COMPOSE_FILE")"
(cd "$COMPOSE_DIR" && docker compose -f "$(basename "$COMPOSE_FILE")" down)
