#!/usr/bin/env bash
set -euo pipefail

original_dir="$PWD"

cd /workspace

export GRADLE_USER_HOME="${GRADLE_USER_HOME:-/workspace/.gradle-docker}"
mkdir -p "$GRADLE_USER_HOME" /workspace/.nows

if [[ -f ./gradlew ]]; then
  chmod +x ./gradlew
fi

cd "$original_dir"
exec "$@"
