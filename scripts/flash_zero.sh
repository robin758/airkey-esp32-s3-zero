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
FLASH_SIZE="4MB"
BIN_PATH=""

while [[ $# -gt 0 ]]; do
  case "$1" in
    -p|--port)       PORT="$2"; shift 2 ;;
    -b|--baud)       BAUD="$2"; shift 2 ;;
    --flash-size)    FLASH_SIZE="$2"; shift 2 ;;
    -h|--help)
      echo "用法: $0 [-p /dev/cu.usbmodemXXXX] [-b 460800] [--flash-size 4MB|8MB] [merged.bin路径]"
      exit 0
      ;;
    *)
      BIN_PATH="$1"; shift ;;
  esac
done

if [[ -z "$BIN_PATH" ]]; then
  if [[ -f "$PROJECT_ROOT/dist/ESP32-S3-Zero-4mb-bridge-merged.bin" ]]; then
    BIN_PATH="$PROJECT_ROOT/dist/ESP32-S3-Zero-4mb-bridge-merged.bin"
  elif [[ -f "$PROJECT_ROOT/prebuilt/lite7-fast/ESP32-S3-SuperMini-0001-bridge-merged.bin" ]]; then
    BIN_PATH="$PROJECT_ROOT/prebuilt/lite7-fast/ESP32-S3-SuperMini-0001-bridge-merged.bin"
  else
    echo "错误：未找到可烧录的 merged.bin，请先编译或手动指定路径。" >&2
    exit 1
  fi
fi

if [[ ! -f "$BIN_PATH" ]]; then
  echo "错误：文件不存在：$BIN_PATH" >&2
  exit 1
fi

ESPTOOL_CMD=""
if command -v esptool.py >/dev/null 2>&1; then
  ESPTOOL_CMD="esptool.py"
elif command -v esptool >/dev/null 2>&1; then
  ESPTOOL_CMD="esptool"
elif python3 -m esptool version >/dev/null 2>&1; then
  ESPTOOL_CMD="python3 -m esptool"
else
  echo "错误：未检测到 esptool。可用 pip3 install esptool 或 source ESP-IDF export.sh。" >&2
  exit 1
fi

if [[ -z "$PORT" ]]; then
  PORTS=( /dev/cu.usbmodem* )
  if [[ ! -e "${PORTS[0]}" ]]; then
    echo "未检测到 /dev/cu.usbmodem* 下载口。"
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
shasum -a 256 "$BIN_PATH"
echo "==> 串口：$PORT（波特率 $BAUD，Flash=$FLASH_SIZE DIO）"

# shellcheck disable=SC2086
$ESPTOOL_CMD --chip esp32s3 --port "$PORT" --baud "$BAUD" \
  --before default_reset --after hard_reset \
  write_flash -z --flash_mode dio --flash_freq 80m --flash_size "$FLASH_SIZE" \
  0x0 "$BIN_PATH"

echo "==> 执行回读校验..."
# shellcheck disable=SC2086
$ESPTOOL_CMD --chip esp32s3 --port "$PORT" --baud "$BAUD" \
  verify_flash --flash_mode dio --flash_freq 80m --flash_size "$FLASH_SIZE" \
  0x0 "$BIN_PATH"

echo "==> 烧录与校验完成！如果未自动退出下载模式，请拔插一次 USB 数据线。"
