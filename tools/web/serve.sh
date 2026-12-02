#!/usr/bin/env bash
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PORT="${1:-8765}"
PY_BIN="$(command -v python3 || echo /opt/homebrew/bin/python3)"
echo "WebHID 调试页已启动：http://localhost:${PORT}/clipboard-debug.html"
echo "请用 Chrome / Edge 打开上述地址（按 Ctrl+C 停止服务）。"
cd "$SCRIPT_DIR"
exec "$PY_BIN" -m http.server "$PORT" --bind 127.0.0.1
