#!/usr/bin/env bash
# 原生编辑器输入闪退 — 设备侧自动点按/输入验收
# 文档：shared/docs/native-editor-input-crash-debug-playbook.md
#
# 用法（模拟器或真机已连上，且已 install debug）：
#   ./scripts/verify-native-editor-input.sh
#
# 可选环境变量：
#   SERIAL    默认优先 emulator-*，避免真机+模拟器并存时误连真机
#   PACKAGE   默认 zhiqiu.app.fileobservers
#   FILE      默认 /sdcard/Download/TextView.java（需已 adb push）
#   TAP_X/Y   点击编辑区坐标，默认 700 1400
#   WAIT_SEC  启动后等待秒数，默认 20
#   ADB       adb 路径，默认 adb
#
# 示例：
#   SERIAL=emulator-5554 ./scripts/verify-native-editor-input.sh

set -euo pipefail

PACKAGE="${PACKAGE:-zhiqiu.app.fileobservers}"
ACTIVITY="${ACTIVITY:-$PACKAGE/.MainActivity}"
FILE="${FILE:-/sdcard/Download/TextView.java}"
TAP_X="${TAP_X:-700}"
TAP_Y="${TAP_Y:-1400}"
WAIT_SEC="${WAIT_SEC:-20}"
ADB="${ADB:-adb}"

# 真机+模拟器同时在线时，默认只打模拟器，避免误装到真机（可用 SERIAL=xxx 覆盖）
if [[ -z "${SERIAL:-}" ]]; then
  SERIAL="$("$ADB" devices | awk '$2=="device" && $1 ~ /^emulator-/{print $1; exit}')"
fi
if [[ -z "${SERIAL:-}" ]]; then
  SERIAL="$("$ADB" devices | awk '$2=="device"{print $1; exit}')"
fi

die() { echo "FAIL: $*" >&2; exit 1; }

command -v "$ADB" >/dev/null || die "找不到 adb：$ADB"
[[ -n "$SERIAL" ]] || die "没有在线 device（adb devices）"
echo "==> 使用设备 SERIAL=$SERIAL"

adb() { command "$ADB" -s "$SERIAL" "$@"; }

echo "==> 检查测试文件 $FILE"
adb shell "test -f '$FILE'" || die "设备上没有 $FILE，请先: adb -s $SERIAL push TextView.java $FILE"

echo "==> 清空 logcat / 冷启动"
adb logcat -c
adb shell am force-stop "$PACKAGE"
adb shell am start -n "$ACTIVITY" >/dev/null

echo "==> 等待首屏 ${WAIT_SEC}s（大文件可能较慢）"
sleep "$WAIT_SEC"

BEFORE="$(adb shell pidof "$PACKAGE" | tr -d '\r' || true)"
[[ -n "$BEFORE" ]] || die "启动后进程不存在（可能启动即崩/ANR）"
echo "PID_before=$BEFORE"

echo "==> tap ($TAP_X,$TAP_Y) + input text 999 / 12345"
adb shell input tap "$TAP_X" "$TAP_Y"
sleep 2
adb shell input text "999"
sleep 2
adb shell input text "12345"
sleep 3

AFTER="$(adb shell pidof "$PACKAGE" | tr -d '\r' || true)"
echo "PID_after=${AFTER:-DEAD}"

# 读取 Compose 暴露的光标行列（HandleLayer contentDescription）
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
CURSOR_DESC="$(adb shell cat /sdcard/ui.xml 2>/dev/null | tr '\"' '\n' | rg -m1 '^editor-cursor-[0-9]+:[0-9]+$' || true)"
EDIT_TEXT="$(adb shell cat /sdcard/ui.xml 2>/dev/null | rg -o 'class="android.widget.EditText"[^>]*text="[^"]*"' | head -1 || true)"
echo "cursor_desc=${CURSOR_DESC:-"(未读到)"}"
echo "edit_text=${EDIT_TEXT:-"(未读到)"}"

FATAL="$(adb logcat -d | rg -n "FATAL EXCEPTION: main|IllegalArgumentException: offset\\(" || true)"

if [[ -z "$AFTER" ]]; then
  echo "$FATAL" | tail -40
  die "输入后进程消失"
fi

if [[ "$BEFORE" != "$AFTER" ]]; then
  echo "$FATAL" | tail -40
  die "输入前后 pid 变化（$BEFORE -> $AFTER）"
fi

if [[ -n "$FATAL" ]]; then
  echo "$FATAL" | tail -40
  die "logcat 仍有 FATAL / offset 越界"
fi

echo "PASS: SERIAL=$SERIAL 同 pid=$AFTER，无 FATAL。输入闪退验收通过。"
