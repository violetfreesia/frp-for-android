#!/usr/bin/env bash
set -euo pipefail

FRP_VERSION="${1:-0.72.1}"
FRP_VERSION="${FRP_VERSION#v}"
ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
TARGET_DIR="${ROOT_DIR}/app/src/main/jniLibs/arm64-v8a"
TARGET_BIN="${TARGET_DIR}/libfrpc.so"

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
