#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DIST_DIR="$ROOT_DIR/.camunda-distribution"
ZIP_FILE="$DIST_DIR/docker-compose-8.9.zip"
DOWNLOAD_URL="https://github.com/camunda/camunda-distributions/releases/download/docker-compose-8.9/docker-compose-8.9.zip"

if ! command -v docker >/dev/null 2>&1; then
  echo "Docker is required. Install Docker Desktop or Docker Engine first." >&2
  exit 1
fi
if ! docker compose version >/dev/null 2>&1; then
  echo "Docker Compose v2 is required (2.24.0 or later)." >&2
  exit 1
fi
if ! command -v curl >/dev/null 2>&1 || ! command -v unzip >/dev/null 2>&1; then
  echo "curl and unzip are required." >&2
  exit 1
fi

mkdir -p "$DIST_DIR"
if [[ ! -f "$ZIP_FILE" ]]; then
  echo "Downloading the official Camunda 8.9 Docker Compose distribution..."
  curl -fL "$DOWNLOAD_URL" -o "$ZIP_FILE"
fi

if [[ ! -f "$DIST_DIR/docker-compose.yaml" && ! -f "$DIST_DIR/docker-compose.yml" ]]; then
  unzip -oq "$ZIP_FILE" -d "$DIST_DIR"
fi

COMPOSE_FILE="$(find "$DIST_DIR" -maxdepth 4 -type f \( -name docker-compose.yaml -o -name docker-compose.yml \) | head -n 1)"
if [[ -z "$COMPOSE_FILE" ]]; then
  echo "Could not locate the official Docker Compose file in $DIST_DIR" >&2
  exit 1
fi

COMPOSE_DIR="$(dirname "$COMPOSE_FILE")"
echo "Starting Camunda from $COMPOSE_DIR"
(cd "$COMPOSE_DIR" && docker compose -f "$(basename "$COMPOSE_FILE")" up -d)

echo
echo "Camunda is starting. It can take a few minutes."
echo "Tasklist: http://localhost:8080/tasklist"
echo "Operate:  http://localhost:8080/operate"
echo "Login:    demo / demo"
echo "gRPC:     localhost:26500"
