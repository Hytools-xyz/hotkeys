#!/usr/bin/env bash
# Install a release HytaleServer.jar into the local Maven repo as com.hypixel.hytale:Server:0.7.2
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
JAR="${1:-}"
VERSION="${HYTALE_API_VERSION:-0.7.2}"

if [[ -z "$JAR" ]]; then
  printf 'Usage: %s /path/to/HytaleServer.jar\n' "$0" >&2
  exit 1
fi
if [[ ! -f "$JAR" ]]; then
  printf 'ERROR: jar not found: %s\n' "$JAR" >&2
  exit 1
fi

cd "$ROOT"
./mvnw -q org.apache.maven.plugins:maven-install-plugin:3.1.4:install-file \
  -Dfile="$JAR" \
  -DgroupId=com.hypixel.hytale \
  -DartifactId=Server \
  -Dversion="$VERSION" \
  -Dpackaging=jar \
  -DgeneratePom=true

printf 'Installed com.hypixel.hytale:Server:%s from %s\n' "$VERSION" "$JAR"
