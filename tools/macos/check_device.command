#!/usr/bin/env bash
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PY_BIN="$(command -v python3 || echo /opt/homebrew/bin/python3)"
"$PY_BIN" "$SCRIPT_DIR/carekey_clip_mac.py" --ping "$@" || true
echo ""
read -r -p "按回车键关闭窗口..." _
