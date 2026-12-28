#!/usr/bin/env bash
set -euo pipefail

REQ_VERSION="${1:-latest}"
ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
TARGET_DIR="${ROOT_DIR}/app/src/main/jniLibs/arm64-v8a"
TARGET_BIN="${TARGET_DIR}/libfrpc.so"

resolve_latest() {
  local auth_header=()
  if [[ -n "${GITHUB_TOKEN:-}" ]]; then
    auth_header=(-H "Authorization: Bearer ${GITHUB_TOKEN}")
  fi
  local tag
  tag=$(curl -fsSL \
    -H "Accept: application/vnd.github+json" \
    "${auth_header[@]}" \
    "https://api.github.com/repos/fatedier/frp/releases/latest" \
    | sed -n 's/.*"tag_name"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' | head -n 1)
  if [[ -z "$tag" ]]; then
    echo "❌ Failed to resolve latest fatedier/frp version from GitHub API" >&2
    exit 1
  fi
  echo "${tag#v}"
}

if [[ "$REQ_VERSION" == "latest" ]]; then
  FRP_VERSION="$(resolve_latest)"
else
  FRP_VERSION="${REQ_VERSION#v}"
fi

mkdir -p "$TARGET_DIR"

TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

URL="https://github.com/fatedier/frp/releases/download/v${FRP_VERSION}/frp_${FRP_VERSION}_linux_arm64.tar.gz"
echo "==> Downloading frp v${FRP_VERSION} (linux_arm64)..."
curl -fsSL -L "$URL" -o "${TMP_DIR}/frp.tar.gz"
tar -xzf "${TMP_DIR}/frp.tar.gz" -C "$TMP_DIR"
cp "${TMP_DIR}/frp_${FRP_VERSION}_linux_arm64/frpc" "$TARGET_BIN"
chmod 755 "$TARGET_BIN"

echo "==> Installed frpc v${FRP_VERSION} -> ${TARGET_BIN}"
ls -lh "$TARGET_BIN"
