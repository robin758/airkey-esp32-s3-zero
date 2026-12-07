#!/usr/bin/env bash
set -euo pipefail

# macOS / Linux 一键烧录脚本（ESP32-S3-Zero）
# 用法示例：
#   ./scripts/flash_zero.sh                                            # 自动刷 dist/ 中最新编译镜像
#   ./scripts/flash_zero.sh prebuilt/lite7-fast/ESP32-S3-SuperMini-0001-bridge-merged.bin
#   ./scripts/flash_zero.sh -p /dev/cu.usbmodem1101 dist/ESP32-S3-Zero-4mb-bridge-merged.bin

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

PORT=""
BAUD="460800"
FLASH_SIZE="keep"
BIN_PATH=""

require_arg() {
  if [[ $# -lt 2 || -z "$2" ]]; then
    echo "错误：参数 $1 缺少值" >&2
    exit 1
  fi
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    -p|--port)       require_arg "$@"; PORT="$2"; shift 2 ;;
    -b|--baud)       require_arg "$@"; BAUD="$2"; shift 2 ;;
    --flash-size)    require_arg "$@"; FLASH_SIZE="$2"; shift 2 ;;
    -h|--help)
      echo "用法: $0 [-p /dev/cu.usbmodemXXXX|/dev/ttyACM0] [-b 460800] [--flash-size keep|4MB|8MB] [merged.bin路径]"
      exit 0
      ;;
    -*)
      echo "错误：未知参数 $1（使用 -h 查看帮助）" >&2
      exit 1
      ;;
    *)
      if [[ -n "$BIN_PATH" ]]; then
        echo "错误：仅支持指定一个固件路径（多余参数：$1）" >&2
        exit 1
      fi
      BIN_PATH="$1"; shift ;;
  esac
done

if [[ -z "$BIN_PATH" ]]; then
  CANDIDATES=()
  if [[ -d "$PROJECT_ROOT/dist" ]]; then
    while IFS= read -r -d '' f; do
      CANDIDATES+=( "$f" )
    done < <(find "$PROJECT_ROOT/dist" -maxdepth 2 -type f -name '*merged.bin' -print0 2>/dev/null)
  fi
  if [[ "${#CANDIDATES[@]}" -eq 0 ]]; then
    echo "错误：未在 dist/ 下找到可烧录的 *merged.bin，请先编译或手动指定路径。" >&2
    exit 1
  fi
  if [[ "${#CANDIDATES[@]}" -gt 1 ]]; then
    echo "检测到 dist/ 下存在多个可烧录固件，请显式指定一个路径以防误刷：" >&2
    printf '  %s\n' "${CANDIDATES[@]}" >&2
    exit 1
  fi
  BIN_PATH="${CANDIDATES[0]}"
fi

if [[ ! -f "$BIN_PATH" ]]; then
  echo "错误：文件不存在：$BIN_PATH" >&2
  exit 1
fi

ESPTOOL_CMD=()
if python3 -m esptool version >/dev/null 2>&1; then
  ESPTOOL_CMD=(python3 -m esptool)
elif command -v esptool >/dev/null 2>&1; then
  ESPTOOL_CMD=(esptool)
elif command -v esptool.py >/dev/null 2>&1; then
  ESPTOOL_CMD=(esptool.py)
else
  echo "错误：未检测到 esptool。可用 pip3 install esptool 或 source ESP-IDF export.sh。" >&2
  exit 1
fi

if [[ -z "$PORT" ]]; then
  PORTS=()
  for p in /dev/cu.usbmodem* /dev/ttyACM* /dev/ttyUSB*; do
    [[ -e "$p" ]] && PORTS+=( "$p" )
  done
  if [[ "${#PORTS[@]}" -eq 0 ]]; then
    echo "未检测到下载串口（/dev/cu.usbmodem* / /dev/ttyACM* / /dev/ttyUSB*）。"
    echo "请按住 ESP32-S3-Zero 上的 BOOT 键不放 → 点按一下 RESET → 松开 BOOT，然后重试。"
    exit 1
  fi
  if [[ "${#PORTS[@]}" -gt 1 ]]; then
    echo "检测到多个串口，请用 -p 指定："
    printf '  %s\n' "${PORTS[@]}"
    exit 1
  fi
  PORT="${PORTS[0]}"
fi

echo "==> 固件：$BIN_PATH"
if command -v sha256sum >/dev/null 2>&1; then
  sha256sum "$BIN_PATH"
else
  shasum -a 256 "$BIN_PATH"
fi
echo "==> 串口：$PORT（波特率 $BAUD，Flash=$FLASH_SIZE DIO）"

# 先保持在下载模式完成写入（--after no_reset），避免切入原生 USB HID 后串口消失导致回读校验失联
"${ESPTOOL_CMD[@]}" --chip esp32s3 --port "$PORT" --baud "$BAUD" \
  --before default_reset --after no_reset \
  write_flash -z --flash_mode dio --flash_freq 80m --flash_size "$FLASH_SIZE" \
  0x0 "$BIN_PATH"

echo "==> 执行回读校验并硬复位启动..."
"${ESPTOOL_CMD[@]}" --chip esp32s3 --port "$PORT" --baud "$BAUD" \
  --before no_reset --after hard_reset \
  verify_flash --flash_mode dio --flash_freq 80m --flash_size "$FLASH_SIZE" \
  0x0 "$BIN_PATH"

echo "==> 烧录与校验完成！如果未自动退出下载模式，请拔插一次 USB 数据线。"
