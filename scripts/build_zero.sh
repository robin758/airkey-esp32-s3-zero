#!/usr/bin/env bash
set -euo pipefail

# macOS / Linux 构建脚本：为 Waveshare ESP32-S3-Zero 编译并合并单文件固件
# 用法示例：
#   ./scripts/build_zero.sh
#   ./scripts/build_zero.sh --bidirectional
#   ./scripts/build_zero.sh --serial 0001 --rgb-order grb --n8r8 --bidirectional
#   IDF_PATH=~/esp/esp-idf ./scripts/build_zero.sh

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
FIRMWARE_DIR="$PROJECT_ROOT/firmware"
BUILD_DIR="$PROJECT_ROOT/build"
OUT_DIR="$PROJECT_ROOT/dist"

SERIAL_NUMBER="AUTO"
DEVICE_NAME="Airkey"
RGB_ORDER_RGB=1
ASCII_ALT=0
USE_N8R8=0
BIDIR_HID=0

require_arg() {
  if [[ $# -lt 2 || -z "$2" ]]; then
    echo "错误：参数 $1 缺少值" >&2
    exit 1
  fi
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --serial)          require_arg "$@"; SERIAL_NUMBER="$2"; shift 2 ;;
    --name)            require_arg "$@"; DEVICE_NAME="$2"; shift 2 ;;
    --rgb-order)
      require_arg "$@"
      if [[ "$2" == "grb" || "$2" == "GRB" ]]; then
        RGB_ORDER_RGB=0
      elif [[ "$2" == "rgb" || "$2" == "RGB" ]]; then
        RGB_ORDER_RGB=1
      else
        echo "错误：--rgb-order 仅支持 rgb 或 grb（收到：$2）" >&2
        exit 1
      fi
      shift 2
      ;;
    --ascii-alt)       ASCII_ALT=1; shift ;;
    --n8r8)            USE_N8R8=1; shift ;;
    --bidirectional)   BIDIR_HID=1; shift ;;
    -h|--help)
      echo "用法: $0 [--serial AUTO|0001] [--name 蓝牙名] [--rgb-order rgb|grb] [--ascii-alt] [--n8r8] [--bidirectional]"
      exit 0
      ;;
    *)
      echo "未知参数: $1" >&2
      exit 1
      ;;
  esac
done

# 尝试自动加载 ESP-IDF 环境
if ! command -v idf.py >/dev/null 2>&1; then
  if [[ -n "${IDF_PATH:-}" && -f "$IDF_PATH/export.sh" ]]; then
    # shellcheck disable=SC1090
    source "$IDF_PATH/export.sh"
  elif [[ -f "$HOME/esp/esp-idf/export.sh" ]]; then
    # shellcheck disable=SC1091
    source "$HOME/esp/esp-idf/export.sh"
  else
    echo "错误：未找到 idf.py。请先安装 ESP-IDF v5.x 并 source export.sh，或设置 IDF_PATH。" >&2
    exit 1
  fi
fi

DEFAULTS="$FIRMWARE_DIR/sdkconfig.defaults"
BIN_SUFFIX="zero_4mb"
if [[ "$USE_N8R8" -eq 1 ]]; then
  DEFAULTS="$DEFAULTS;$FIRMWARE_DIR/sdkconfig.zero_n8r8.defaults"
  BIN_SUFFIX="zero_n8r8"
fi

PROFILE_NAME="keyboard_only"
USB_PRODUCT="USB HID Keyboard"
if [[ "$BIDIR_HID" -eq 1 ]]; then
  DEFAULTS="$DEFAULTS;$FIRMWARE_DIR/sdkconfig.bidirectional_hid.defaults"
  PROFILE_NAME="bidirectional_hid"
  USB_PRODUCT="Airkey Dual HID"
fi

BUILD_PROFILE_DIR="$BUILD_DIR/${BIN_SUFFIX}-${PROFILE_NAME}"
mkdir -p "$BUILD_PROFILE_DIR" "$OUT_DIR"

# 若 sdkconfig.defaults 较构建目录中的旧 sdkconfig 更新，主动清除陈旧 sdkconfig 以免新默认值被屏蔽
if [[ -f "$BUILD_PROFILE_DIR/sdkconfig" ]]; then
  IFS=';' read -r -a _def_arr <<< "$DEFAULTS"
  for _df in "${_def_arr[@]}"; do
    if [[ -f "$_df" && "$_df" -nt "$BUILD_PROFILE_DIR/sdkconfig" ]]; then
      echo "==> 检测到 $_df 更新，清理陈旧 sdkconfig"
      rm -f "$BUILD_PROFILE_DIR/sdkconfig"
      break
    fi
  done
fi

echo "==> 开始编译 ESP32-S3-Zero 固件 (profile=$PROFILE_NAME, serial=$SERIAL_NUMBER, rgb_order=$RGB_ORDER_RGB, ascii_alt=$ASCII_ALT, board=$BIN_SUFFIX)"
idf.py -C "$FIRMWARE_DIR" -B "$BUILD_PROFILE_DIR" \
  "-DSDKCONFIG=$BUILD_PROFILE_DIR/sdkconfig" \
  "-DSDKCONFIG_DEFAULTS=$DEFAULTS" \
  "-DBRIDGE_DEVICE_NAME=$DEVICE_NAME" \
  "-DBRIDGE_USB_PRODUCT_NAME=$USB_PRODUCT" \
  "-DBRIDGE_USB_MANUFACTURER=Generic" \
  "-DBRIDGE_SERIAL_NUMBER=$SERIAL_NUMBER" \
  "-DRGB_LED_COLOR_ORDER_RGB=$RGB_ORDER_RGB" \
  "-DDEFAULT_ASCII_ALT_IN_GBK=$ASCII_ALT" \
  "-DENABLE_BIDIRECTIONAL_HID=$BIDIR_HID" \
  build

FW_VERSION="$(python3 -c 'import json,sys;print(json.load(open(sys.argv[1]))["version"])' "$PROJECT_ROOT/version.json" 2>/dev/null || echo "dev")"
OUT_NAME="Airkey-FW-v${FW_VERSION}-${BIN_SUFFIX}-${PROFILE_NAME}-merged.bin"
OUT_BIN="$OUT_DIR/$OUT_NAME"
echo "==> 合并完整烧录镜像到 $OUT_BIN"
(
  cd "$BUILD_PROFILE_DIR"
  if python3 -m esptool version >/dev/null 2>&1; then
    python3 -m esptool --chip esp32s3 merge_bin -o "$OUT_BIN" @flash_args
  elif command -v esptool >/dev/null 2>&1; then
    esptool --chip esp32s3 merge_bin -o "$OUT_BIN" @flash_args
  else
    esptool.py --chip esp32s3 merge_bin -o "$OUT_BIN" @flash_args
  fi
)

(
  cd "$OUT_DIR"
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum "$OUT_NAME" | tee "SHA256SUMS-${BIN_SUFFIX}-${PROFILE_NAME}.txt"
  else
    shasum -a 256 "$OUT_NAME" | tee "SHA256SUMS-${BIN_SUFFIX}-${PROFILE_NAME}.txt"
  fi
)
echo "==> 构建完成：$OUT_BIN"
