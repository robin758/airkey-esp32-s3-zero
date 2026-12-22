#!/usr/bin/env bash
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PORT="${1:-8765}"
PY_BIN=""
for cand in /opt/homebrew/bin/python3 /usr/local/bin/python3 "$(command -v python3 2>/dev/null || true)" /usr/bin/python3; do
  if [[ -z "$cand" || ! -x "$cand" ]]; then
    continue
  fi
  if [[ "$cand" == "/usr/bin/python3" ]] && [[ "$(uname)" == "Darwin" ]] && ! xcode-select -p >/dev/null 2>&1; then
    continue
  fi
  PY_BIN="$cand"
  break
done
if [[ -z "$PY_BIN" ]]; then
  echo "错误：未找到可用的 python3，请在终端执行 xcode-select --install 或安装 Python 3。" >&2
  exit 1
fi
echo "WebHID 调试页已启动：http://localhost:${PORT}/clipboard-debug.html"
echo "请用 Chrome / Edge 打开上述地址（按 Ctrl+C 停止服务）。"
cd "$SCRIPT_DIR"
exec "$PY_BIN" -m http.server "$PORT" --bind 127.0.0.1
