#!/usr/bin/env bash
set -euo pipefail
set +x

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="${B2_ENV_FILE:-${ROOT_DIR}/.env}"
MAVEN_SOURCE="${B2_MAVEN_SOURCE:-${ROOT_DIR}/.publishing/maven}"
RELEASE_ROOT="${B2_RELEASE_SOURCE_ROOT:-${ROOT_DIR}/.publishing/releases/nows}"
BUCKET="${B2_BUCKET:-nows-space-files}"
MAVEN_PREFIX="${B2_MAVEN_PREFIX:-maven}"
RELEASE_PREFIX="${B2_RELEASE_PREFIX:-releases/nows}"

fail() {
    printf 'B2 dry-run error: %s\n' "$1" >&2
    exit 1
}

[[ -f "$ENV_FILE" ]] || fail "Cannot find .env at ${ENV_FILE}. Keep it local; do not commit or upload it."
command -v rclone >/dev/null 2>&1 || fail "rclone is not installed."

B2_KEY_ID=""
B2_KEY_NAME=""
B2_APPLICATION_KEY=""

# Parse only the three expected values. Do not source .env as shell code.
while IFS= read -r line || [[ -n "$line" ]]; do
    line="${line%$'\r'}"
    [[ "$line" =~ ^[[:space:]]*(#|$) ]] && continue
    [[ "$line" == *=* ]] || continue

    key="${line%%=*}"
    value="${line#*=}"
    key="${key//[[:space:]]/}"
    value="${value#"${value%%[![:space:]]*}"}"
    value="${value%"${value##*[![:space:]]}"}"

    if (( ${#value} >= 2 )); then
        first="${value:0:1}"
        last="${value: -1}"
        if [[ ( "$first" == '"' && "$last" == '"' ) || ( "$first" == "'" && "$last" == "'" ) ]]; then
            value="${value:1:${#value}-2}"
        fi
    fi

    case "$key" in
        keyID) B2_KEY_ID="$value" ;;
        keyName) B2_KEY_NAME="$value" ;;
        applicationKey) B2_APPLICATION_KEY="$value" ;;
    esac
done < "$ENV_FILE"

[[ -n "$B2_KEY_ID" ]] || fail ".env is missing keyID."
[[ -n "$B2_APPLICATION_KEY" ]] || fail ".env is missing applicationKey."

export RCLONE_CONFIG_B2_TYPE=b2
export RCLONE_CONFIG_B2_ACCOUNT="$B2_KEY_ID"
export RCLONE_CONFIG_B2_KEY="$B2_APPLICATION_KEY"
export RCLONE_CONFIG_B2_HARD_DELETE=false

VERSION="${1:-$(sed -n 's/^nows_version=//p' "${ROOT_DIR}/gradle.properties" | head -n 1)}"
[[ "$VERSION" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || fail "Invalid Loader version: ${VERSION}"

MAVEN_DEST="b2:${BUCKET}/${MAVEN_PREFIX}"
RELEASE_SOURCE="${RELEASE_ROOT}/${VERSION}"
RELEASE_DEST="b2:${BUCKET}/${RELEASE_PREFIX}/${VERSION}"

[[ -d "$MAVEN_SOURCE" ]] || fail "Maven staging directory does not exist: ${MAVEN_SOURCE}. Run ./gradlew publishLayout first."
[[ -d "$RELEASE_SOURCE" ]] || fail "Release staging directory does not exist: ${RELEASE_SOURCE}. Run ./gradlew publishLayout first."
find "$MAVEN_SOURCE" -type f -print -quit | grep -q . || fail "Maven staging directory is empty."
find "$RELEASE_SOURCE" -type f -print -quit | grep -q . || fail "Release staging directory is empty."

printf 'Backblaze B2 credential: %s\n' "${B2_KEY_NAME:-keyName not set}"
printf 'Maven source:   %s\n' "$MAVEN_SOURCE"
printf 'Maven target:   %s\n' "${BUCKET}/${MAVEN_PREFIX}/space/..."
printf 'Release source: %s\n' "$RELEASE_SOURCE"
printf 'Release target: %s\n' "${BUCKET}/${RELEASE_PREFIX}/${VERSION}/..."
printf '\nSimulating Maven upload (no remote changes):\n'
rclone copy "$MAVEN_SOURCE" "$MAVEN_DEST" \
    --checksum --transfers 1 --checkers 4 --stats 10s --dry-run --verbose

printf '\nSimulating release upload (no remote changes):\n'
rclone copy "$RELEASE_SOURCE" "$RELEASE_DEST" \
    --checksum --transfers 1 --checkers 4 --stats 10s --dry-run --verbose

printf '\nDry-run completed. No files were uploaded, overwritten, or deleted.\n'
printf 'This verifies authentication, bucket/path access and the planned copy set; it does not prove write permission.\n'
